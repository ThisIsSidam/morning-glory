package app.morning.glory.core.utils

import app.morning.glory.core.alarmlog.AlarmLog
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import app.morning.glory.MainActivity
import app.morning.glory.core.extensions.friendly
import app.morning.glory.core.extensions.toLocalTime
import app.morning.glory.core.extensions.truncateToSeconds
import app.morning.glory.core.notifications.AppNotificationManager
import app.morning.glory.core.notifications.NotificationChannelType
import app.morning.glory.core.receivers.AlarmReceiver
import app.morning.glory.core.receivers.WakeCheckAlarmReceiver
import app.morning.glory.core.service.AlarmService
import java.util.Calendar

enum class AlarmType(val requestCode: Int) {
    SLEEP(123),
    NAP(111),
    ;

    companion object {
        fun valueOfOrNull(name: String?): AlarmType? =
            name?.let { entries.find { it.name == name } }
    }

    fun updatePrefs(time: Calendar?) {
        when (this) {
            SLEEP -> AppPreferences.sleepAlarmTime = time
            NAP -> AppPreferences.napAlarmTime = time
        }
    }

    /** How often the pending alarm has been snoozed; 0 for an alarm that was set normally. */
    fun savedSnoozeCount(): Int = AppPreferences.snoozeCount(name)

    fun saveSnoozeCount(count: Int) = AppPreferences.setSnoozeCount(name, count)

    /** The time this alarm was last saved for, or null when none is set. */
    fun savedTime(): Calendar? = when (this) {
        SLEEP -> AppPreferences.sleepAlarmTime
        NAP -> AppPreferences.napAlarmTime
    }
}

object AppAlarmManager {

    private const val TAG = "AppAlarmManager"

    const val ALARM_TYPE_EXTRA_KEY: String = "alarm-type"
    const val SNOOZE_COUNT_EXTRA_KEY: String = "snooze_count"
    private const val WAKE_CHECK_ALARM_REQUEST_CODE = 2345
    private const val SHOW_ALARMS_REQUEST_CODE = 3456

    /**
     * Creates the PendingIntent for the alarm: a broadcast to [AlarmReceiver], which starts the
     * ring. Used in alarm scheduling and cancelling.
     */
    fun getAlarmPendingIntent(
        context: Context, type: AlarmType, snoozeCount: Int = 0
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = CustomActions.alarmTriggered(context)
            putExtra(ALARM_TYPE_EXTRA_KEY, type.name)
            putExtra(SNOOZE_COUNT_EXTRA_KEY, snoozeCount)
        }

        return PendingIntent.getBroadcast(
            context,
            type.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Versions before 1.2.1 started the service straight from the alarm. An alarm they registered
     * survives an update, so it is cancelled here or the alarm would ring twice.
     */
    private fun cancelLegacyAlarm(context: Context, type: AlarmType) {
        val intent = Intent(context, AlarmService::class.java).apply {
            action = CustomActions.alarmTriggered(context)
        }
        val legacy = PendingIntent.getForegroundService(
            context, type.requestCode, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(legacy)
        legacy.cancel()
    }

    fun getWakeCheckAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WakeCheckAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            WAKE_CHECK_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** What the system's clock and lock screen open when the user taps the next-alarm entry. */
    private fun showAlarmsPendingIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            SHOW_ALARMS_REQUEST_CODE,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /**
     * Registers the alarm with `setAlarmClock`. Unlike an ordinary exact alarm it is exempt from
     * Doze and from the exact-alarm quotas, it wakes the phone, and the system lists it as the
     * user's next alarm, which makes manufacturers' battery managers far less likely to drop it.
     */
    private fun registerAlarmClock(context: Context, type: AlarmType, timeMillis: Long, snoozeCount: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(timeMillis, showAlarmsPendingIntent(context)),
            getAlarmPendingIntent(context, type, snoozeCount)
        )
    }

    /**
     * If the local time of calendar instance is different, it saves the new time
     * and then schedules the alarm
     */
    fun scheduleDailyAlarm(context: Context, time: Calendar) {
        val truncatedTime = time.truncateToSeconds()
        val oldDaily = AppPreferences.dailyAlarm
        val localTime = truncatedTime.toLocalTime()
        if (localTime != oldDaily) {
            AppPreferences.dailyAlarm = localTime
        }
        scheduleAlarm(context, time, AlarmType.SLEEP)
    }

    /**
     * [remindIfAlreadyDue]: whether a sleep alarm that is less than the reminder lead time away gets
     * its reminder straight away (right for a newly set alarm). Registering an existing alarm
     * again passes false so the reminder is not shown a second time.
     */
    fun scheduleAlarm(
        context: Context,
        time: Calendar,
        type: AlarmType,
        remindIfAlreadyDue: Boolean = true,
        snoozeCount: Int = 0,
    ) {
        val truncatedTime = time.truncateToSeconds()
        type.updatePrefs(truncatedTime)

        cancelLegacyAlarm(context, type)
        type.saveSnoozeCount(snoozeCount)
        registerAlarmClock(context, type, truncatedTime.timeInMillis, snoozeCount)
        AlarmLog.add(context, TAG, "set $type alarm for ${truncatedTime.friendly(context)} (alarm clock)")

        // Before the main alarm time, a pre-alarm notification will be shown. Only for sleep
        // alarms, and it must never stop the alarm itself from being scheduled.
        if (type == AlarmType.SLEEP) {
            val wakeCheck = truncatedTime.clone() as Calendar
            wakeCheck.add(Calendar.MINUTE, -AppPreferences.wakeCheckAlarmTime)
            if (remindIfAlreadyDue || wakeCheck.timeInMillis > System.currentTimeMillis()) {
                scheduleWakeCheck(context, wakeCheck.timeInMillis)
            }
        }
    }

    private fun scheduleWakeCheck(context: Context, timeMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = getWakeCheckAlarmPendingIntent(context)
        AlarmLog.add(context, TAG, "set reminder for ${java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(timeMillis))}")
        try {
            val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (exactAllowed) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pending)
            }
        } catch (e: SecurityException) {
            AlarmLog.add(context, TAG, "exact reminder not allowed; using an inexact one", e)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pending)
        }
    }

    fun snoozeAlarm(context: Context, time: Calendar, type: AlarmType, snoozeCount: Int) {
        val truncatedTime = time.truncateToSeconds()
        type.updatePrefs(truncatedTime)

        type.saveSnoozeCount(snoozeCount)
        registerAlarmClock(context, type, truncatedTime.timeInMillis, snoozeCount)
        AlarmLog.add(context, TAG, "snoozed $type alarm to ${truncatedTime.friendly(context)} (snooze $snoozeCount)")
    }

    fun cancelAlarm(context: Context, type: AlarmType) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        type.updatePrefs(null)

        AlarmLog.add(context, TAG, "cancelled $type alarm")
        type.saveSnoozeCount(0)
        val pendingIntent = getAlarmPendingIntent(context, type)

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        cancelLegacyAlarm(context, type)

        if (type == AlarmType.SLEEP) {
            val wakeCheckPendingIntent = getWakeCheckAlarmPendingIntent(context)
            alarmManager.cancel(wakeCheckPendingIntent)
            wakeCheckPendingIntent.cancel()

            // Also clear the notification if it's already showing
            AppNotificationManager.getNotificationManager(context)
                .cancel(WakeCheckAlarmReceiver.WAKE_CHECK_ALARM_CODE)
        }
    }

    /**
     * Sets the next occurrence of the daily sleep alarm, if there is one. Called the moment the
     * alarm rings, so the next day never depends on this ring being dismissed properly.
     */
    fun scheduleNextDailyAlarm(context: Context) {
        val daily = AppPreferences.dailyAlarm ?: return
        scheduleAlarm(context, AlarmSchedule.nextDaily(Calendar.getInstance(), daily), AlarmType.SLEEP)
    }

    /**
     * Makes sure a daily alarm has a future occurrence; one that is already set is left alone.
     * A one-off alarm that is over is cleared.
     */
    fun ensureNextAlarm(context: Context) {
        val now = System.currentTimeMillis()
        val saved = AlarmType.SLEEP.savedTime()
        if (AppPreferences.dailyAlarm != null) {
            if (saved == null || saved.timeInMillis <= now) scheduleNextDailyAlarm(context)
        } else if (saved != null && saved.timeInMillis <= now) {
            AlarmType.SLEEP.updatePrefs(null)
        }
    }

    /**
     * Registers every saved alarm with the system again, because the system forgets them when the
     * phone restarts and can lose them when the clock, the time zone or the app changes.
     *
     * [ringIfJustMissed]: an alarm that came due only moments ago (the phone was starting up) still
     * rings; one that is further past is reported as missed instead of waking you at the wrong time.
     * Used for restarts; when the app is merely opened a past alarm has already had its chance.
     */
    fun restoreAlarms(context: Context, ringIfJustMissed: Boolean) {
        val now = System.currentTimeMillis()
        AlarmType.entries.forEach { type ->
            val saved = type.savedTime() ?: return@forEach
            val verdict = AlarmSchedule.judge(saved.timeInMillis, now)
            AlarmLog.add(context, TAG, "restoring $type alarm (${saved.friendly(context)}): $verdict")
            when {
                verdict == AlarmSchedule.Verdict.UPCOMING ->
                    scheduleAlarm(context, saved, type, remindIfAlreadyDue = false, snoozeCount = type.savedSnoozeCount())

                verdict == AlarmSchedule.Verdict.RING_NOW && ringIfJustMissed && !AlarmService.isRunning ->
                    // A time in the past makes the system deliver it straight away.
                    scheduleAlarm(context, saved, type, remindIfAlreadyDue = false, snoozeCount = type.savedSnoozeCount())

                else -> {
                    if (ringIfJustMissed && verdict == AlarmSchedule.Verdict.MISSED) {
                        notifyMissed(context, saved)
                    }
                    if (type == AlarmType.SLEEP && AppPreferences.dailyAlarm != null) {
                        scheduleNextDailyAlarm(context)
                    } else {
                        type.updatePrefs(null)
                    }
                }
            }
        }
    }

    private fun notifyMissed(context: Context, time: Calendar) {
        try {
            NotificationChannelType.createAllChannels(context)
            AppNotificationManager.getNotificationManager(context).notify(
                AppNotificationManager.MISSED_ALARM_NOTIFICATION_ID,
                AppNotificationManager.createMissedAlarmNotification(context, time.friendly(context))
            )
        } catch (e: Exception) {
            Log.w(TAG, "Could not post the missed alarm notification", e)
        }
    }
}
