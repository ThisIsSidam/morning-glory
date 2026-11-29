package app.morning.glory.core.receivers

import app.morning.glory.core.alarmlog.AlarmLog
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import app.morning.glory.R
import app.morning.glory.core.notifications.AppNotificationManager
import app.morning.glory.core.notifications.NotificationChannelType
import app.morning.glory.core.utils.AlarmType
import app.morning.glory.core.utils.AppAlarmManager
import app.morning.glory.core.utils.AppPreferences

/**
 * The reminder before a sleep alarm ("dismiss it if you are already awake"). It doubles as a
 * checkpoint: with the alarm minutes away it registers the alarm with the system again, so an alarm
 * the system lost since it was set still rings, and it removes itself when the alarm is due so it
 * can never be left behind as a stale "Dismiss" in place of the ringing alarm.
 */
class WakeCheckAlarmReceiver: BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        runCatching { AppPreferences.init(app) }

        val alarmTime = runCatching { AppPreferences.sleepAlarmTime }.getOrNull()
        val untilAlarm = alarmTime?.timeInMillis?.minus(System.currentTimeMillis())

        if (alarmTime != null && untilAlarm != null && untilAlarm > 0) {
            AlarmLog.add(app, TAG, "reminder shown; re-registering the sleep alarm due in ${untilAlarm / 1000}s")
            runCatching {
                AppAlarmManager.scheduleAlarm(app, alarmTime, AlarmType.SLEEP, remindIfAlreadyDue = false)
            }.onFailure { AlarmLog.add(app, TAG, "could not re-register the alarm", it) }
        }

        if (alarmTime == null || untilAlarm == null || untilAlarm <= 0) {
            AlarmLog.add(app, TAG, "reminder shown, but no upcoming sleep alarm is saved")
        }

        val actionIntent = Intent(app, StopAlarmReceiver::class.java).putExtra(
            AppAlarmManager.ALARM_TYPE_EXTRA_KEY, AlarmType.SLEEP.toString()
        )

        val actionPendingIntent = PendingIntent.getBroadcast(
            app,
            WAKE_CHECK_ALARM_CODE,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        NotificationChannelType.createAllChannels(app)
        val notification = AppNotificationManager.createActionNotification(
            app,
            actionPendingIntent,
            contentText = "Oi! Dismiss the alarm if you're already awake.",
            actionText = "Dismiss Alarm",
            actionIcon = R.drawable.round_stop_24,
            timeoutAfterMillis = (untilAlarm ?: DEFAULT_TIMEOUT_MILLIS).coerceAtLeast(MIN_TIMEOUT_MILLIS)
        )
        val manager : NotificationManager = AppNotificationManager.getNotificationManager(app)
        manager.notify(WAKE_CHECK_ALARM_CODE, notification)
    }

    companion object {
        private const val TAG = "WakeCheckReceiver"
        private const val DEFAULT_TIMEOUT_MILLIS = 30 * 60 * 1000L
        private const val MIN_TIMEOUT_MILLIS = 60 * 1000L

        /**
         * A Code used both as pending intent's request code
         * and the notification's id.
         */
        const val WAKE_CHECK_ALARM_CODE = 5123
    }
}
