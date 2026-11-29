package app.morning.glory.core.notifications

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.morning.glory.R

object AppNotificationManager {

    /** The ringing alarm's notification: the foreground service's, or the backup that replaces it. */
    const val ALARM_NOTIFICATION_ID = 111

    /** Notifications for alarms that could not ring; one per alarm type is plenty. */
    const val MISSED_ALARM_NOTIFICATION_ID = 112

    fun getNotificationManager(context: Context): NotificationManager {
        return ContextCompat.getSystemService(context, NotificationManager::class.java)!!
    }

    /**
     * The reminder before the alarm. [timeoutAfterMillis] removes it by itself, so a reminder for an
     * alarm that has come and gone can never sit there pretending to be the alarm.
     */
    fun createActionNotification(
        context: Context,
        actionIntent: PendingIntent,
        actionText: String,
        actionIcon: Int,
        contentText: String,
        timeoutAfterMillis: Long? = null,
    ): Notification {
        val contentTitle = context.getString(R.string.alarm_notification_title)

        return NotificationCompat.Builder(context, NotificationChannelType.ALARMS.id)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(actionIcon, actionText, actionIntent)
            .setAutoCancel(true)
            .apply { if (timeoutAfterMillis != null) setTimeoutAfter(timeoutAfterMillis) }
            .build()
    }

    /**
     * The ringing alarm. [stopIntent] is only given when nothing locks the dismissal; with a QR or
     * Steps lock the alarm can only be ended from its screen, so there is no Stop here.
     */
    fun createAlarmNotification(
        context: Context,
        fullScreenPendingIntent: PendingIntent,
        snoozeIntent: PendingIntent? = null,
        stopIntent: PendingIntent? = null,
    ): Notification {
        val contentTitle = context.getString(R.string.alarm_notification_title)
        val contentText = context.getString(R.string.alarm_notification_content)

        return NotificationCompat.Builder(context, NotificationChannelType.RINGING.id)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            // Android 12 holds a foreground service's notification back for up to 10 seconds unless
            // told otherwise; an alarm cannot wait.
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .apply {
                if (snoozeIntent != null) {
                    addAction(0, context.getString(R.string.alarm_action_snooze), snoozeIntent)
                }
                if (stopIntent != null) {
                    addAction(0, context.getString(R.string.alarm_action_stop), stopIntent)
                }
            }
            .build()
    }

    /**
     * Posted when the alarm service could not be started. The channel makes the system play the
     * default alarm sound and vibrate, over and over, until the alarm screen is opened.
     */
    fun createFallbackAlarmNotification(
        context: Context,
        fullScreenPendingIntent: PendingIntent,
    ): Notification {
        val notification = NotificationCompat.Builder(context, NotificationChannelType.FALLBACK.id)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.alarm_notification_title))
            .setContentText(context.getString(R.string.alarm_notification_content))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .setAutoCancel(true)
            .build()
        notification.flags = notification.flags or Notification.FLAG_INSISTENT
        return notification
    }

    /** An alarm that could not ring (the phone was off, or the clock jumped past it). */
    fun createMissedAlarmNotification(context: Context, timeText: String): Notification =
        NotificationCompat.Builder(context, NotificationChannelType.GENERAL.id)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.alarm_missed_title))
            .setContentText(context.getString(R.string.alarm_missed_content, timeText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .build()
}
