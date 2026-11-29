package app.morning.glory.core.receivers

import app.morning.glory.core.alarmlog.AlarmLog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import app.morning.glory.core.utils.AppAlarmManager
import app.morning.glory.core.utils.AppPreferences

/**
 * Registers the saved alarms with the system again whenever it may have forgotten them: after a
 * restart, after the app is updated, and when the clock or the time zone changes.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in HANDLED_ACTIONS) return
        val app = context.applicationContext
        AppPreferences.init(app)
        AlarmLog.add(app, TAG, "restoring alarms after ${action.substringAfterLast('.')}")

        // Daily alarms are wall-clock times: in a new time zone, "7:00" is a different moment.
        if (action == Intent.ACTION_TIMEZONE_CHANGED && AppPreferences.dailyAlarm != null) {
            AppAlarmManager.scheduleNextDailyAlarm(app)
        }
        AppAlarmManager.restoreAlarms(app, ringIfJustMissed = true)
    }

    private companion object {
        const val TAG = "BootReceiver"

        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
        )
    }
}
