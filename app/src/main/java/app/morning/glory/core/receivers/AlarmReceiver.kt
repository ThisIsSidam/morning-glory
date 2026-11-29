package app.morning.glory.core.receivers

import app.morning.glory.core.alarmlog.AlarmDiagnostics
import app.morning.glory.core.alarmlog.AlarmLog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import app.morning.glory.core.notifications.AppNotificationManager
import app.morning.glory.core.service.AlarmRinger
import app.morning.glory.core.utils.AlarmType
import app.morning.glory.core.utils.AlarmWakeLock
import app.morning.glory.core.utils.AppAlarmManager
import app.morning.glory.core.utils.AppPreferences

/**
 * Where the system delivers a due alarm (set with `setAlarmClock`, which Doze and most battery
 * managers let through). Everything that must happen at the moment of ringing starts here, in the
 * order of how bad it is to lose it: keep the CPU awake, clear the reminder, make sure tomorrow's
 * alarm exists, then start the ring.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        val type = AlarmType.valueOfOrNull(intent?.getStringExtra(AppAlarmManager.ALARM_TYPE_EXTRA_KEY))
        if (type == null) {
            Log.w(TAG, "Alarm broadcast without a known alarm type: $intent")
            return
        }
        val snoozeCount = intent?.getIntExtra(AppAlarmManager.SNOOZE_COUNT_EXTRA_KEY, 0) ?: 0

        // Held until the service has taken over (it holds the lock for as long as it rings).
        AlarmWakeLock.acquire(app, START_LOCK_MILLIS)

        runCatching { AppPreferences.init(app) }

        val due = runCatching { type.savedTime()?.timeInMillis }.getOrNull()
        val lateBy = due?.let { (System.currentTimeMillis() - it) / 1000 }
        AlarmLog.add(app, TAG, "$type alarm fired, snooze $snoozeCount" + (lateBy?.let { ", ${it}s after its time" } ?: ""))
        AlarmLog.add(app, TAG, "state: " + AlarmDiagnostics.snapshot(app))

        runCatching {
            AppNotificationManager.getNotificationManager(app)
                .cancel(WakeCheckAlarmReceiver.WAKE_CHECK_ALARM_CODE)
        }

        // Tomorrow's alarm is set now, not when this one is dismissed: if the phone kills the
        // ringing process, or the user never gets to dismiss, the next day still rings.
        if (type == AlarmType.SLEEP) {
            runCatching { AppAlarmManager.scheduleNextDailyAlarm(app) }
                .onFailure { AlarmLog.add(app, TAG, "could not set tomorrow's alarm", it) }
        }

        AlarmRinger.ring(app, type, snoozeCount)
    }

    private companion object {
        const val TAG = "AlarmReceiver"
        const val START_LOCK_MILLIS = 60_000L
    }
}
