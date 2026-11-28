package app.morning.glory.core.service

import app.morning.glory.core.alarmlog.AlarmLog
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import androidx.core.content.ContextCompat
import app.morning.glory.core.notifications.AppNotificationManager
import app.morning.glory.core.notifications.NotificationChannelType
import app.morning.glory.core.utils.AlarmType
import app.morning.glory.core.utils.AppAlarmManager
import app.morning.glory.core.utils.CustomActions
import app.morning.glory.ui.alarm.AlarmActivity

/**
 * Starts a ringing alarm and makes sure something rings even when the normal way fails.
 *
 * 1. The foreground service plays the sound and shows the screen (the normal way).
 * 2. If the system refuses to start it, a backup notification is posted whose channel makes the
 *    system itself play the default alarm sound, with a full-screen intent to the alarm screen.
 * 3. When the alarm screen opens from that backup it starts the service itself, which is always
 *    allowed because the screen is visible.
 */
object AlarmRinger {
    private const val TAG = "AlarmRinger"

    /** Boolean extra on the alarm screen's intent: start the alarm service if it is not running. */
    const val START_SERVICE_EXTRA_KEY = "start-service"

    fun serviceIntent(context: Context, type: AlarmType, snoozeCount: Int): Intent =
        Intent(context, AlarmService::class.java).apply {
            action = CustomActions.alarmTriggered(context)
            putExtra(AppAlarmManager.ALARM_TYPE_EXTRA_KEY, type.name)
            putExtra(AppAlarmManager.SNOOZE_COUNT_EXTRA_KEY, snoozeCount)
        }

    /** Starts the foreground service; false when the system refused (the caller falls back). */
    fun startService(context: Context, type: AlarmType, snoozeCount: Int): Boolean =
        try {
            ContextCompat.startForegroundService(context, serviceIntent(context, type, snoozeCount))
            true
        } catch (e: Exception) {
            AlarmLog.add(context, TAG, "the alarm service could not be started", e)
            false
        }

    /** The whole of "make this alarm ring now": the service, or else the backup notification. */
    fun ring(context: Context, type: AlarmType, snoozeCount: Int) {
        val started = startService(context, type, snoozeCount)
        if (started) {
            AlarmLog.add(context, TAG, "alarm service start requested")
        } else {
            fallBack(context, type, snoozeCount)
        }
        openScreenIfDeviceIsIdle(context, type, snoozeCount, startServiceFromScreen = !started)
    }

    /**
     * The notification's full-screen intent is the official way to put the alarm screen up, but
     * some phones (vivo among them) do not always honour it. An alarm that has just fired may start
     * an activity itself, so when the phone is asleep or locked the screen is opened directly too.
     * When the phone is in use the notification pops up instead, as Android intends.
     */
    private fun openScreenIfDeviceIsIdle(
        context: Context, type: AlarmType, snoozeCount: Int, startServiceFromScreen: Boolean
    ) {
        try {
            val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            if (power.isInteractive && !keyguard.isKeyguardLocked) {
                AlarmLog.add(context, TAG, "phone is in use: the notification pops up instead of the full screen")
                return
            }
            val screen = Intent(context, AlarmActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(AppAlarmManager.ALARM_TYPE_EXTRA_KEY, type.name)
                .putExtra(AppAlarmManager.SNOOZE_COUNT_EXTRA_KEY, snoozeCount)
                .putExtra(START_SERVICE_EXTRA_KEY, startServiceFromScreen)
            context.startActivity(screen)
            AlarmLog.add(context, TAG, "alarm screen started directly (phone asleep or locked)")
        } catch (e: Exception) {
            AlarmLog.add(context, TAG, "could not start the alarm screen directly", e)
        }
    }

    /** The backup: a notification whose channel makes the system itself sound the alarm. */
    fun fallBack(context: Context, type: AlarmType, snoozeCount: Int) {
        AlarmLog.add(context, TAG, "posting the backup alarm notification")
        try {
            NotificationChannelType.createAllChannels(context)
            val screen = Intent(context, AlarmActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(AppAlarmManager.ALARM_TYPE_EXTRA_KEY, type.name)
                .putExtra(AppAlarmManager.SNOOZE_COUNT_EXTRA_KEY, snoozeCount)
                .putExtra(START_SERVICE_EXTRA_KEY, true)
            val pending = PendingIntent.getActivity(
                context, 1, screen, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            AppNotificationManager.getNotificationManager(context).notify(
                AppNotificationManager.ALARM_NOTIFICATION_ID,
                AppNotificationManager.createFallbackAlarmNotification(context, pending)
            )
        } catch (e: Exception) {
            AlarmLog.add(context, TAG, "the backup alarm notification could not be posted", e)
        }
    }
}
