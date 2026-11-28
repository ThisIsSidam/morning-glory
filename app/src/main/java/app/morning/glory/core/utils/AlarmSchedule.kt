package app.morning.glory.core.utils

import app.morning.glory.core.extensions.applyLocalTime
import java.time.LocalTime
import java.util.Calendar

/** Pure time arithmetic for the alarm scheduler, kept free of Android so the JVM can test it. */
object AlarmSchedule {

    /**
     * How long after its time an alarm may still ring when the phone only notices it late (it was
     * off, or the clock jumped). Later than this it counts as missed and is not sounded.
     */
    const val LATE_RING_GRACE_MILLIS = 10 * 60 * 1000L

    /**
     * The first moment at [time] of day strictly after [now]. Day arithmetic goes through
     * [Calendar], so a daylight-saving change cannot shift the alarm off its wall-clock time.
     */
    fun nextDaily(now: Calendar, time: LocalTime): Calendar {
        val next = (now.clone() as Calendar).applyLocalTime(time)
        while (next.timeInMillis <= now.timeInMillis) {
            next.add(Calendar.DAY_OF_YEAR, 1)
            next.applyLocalTime(time)
        }
        return next
    }

    /** What to do with a saved alarm when the app finds it again after a reboot or a clock change. */
    enum class Verdict { UPCOMING, RING_NOW, MISSED }

    fun judge(alarmMillis: Long, nowMillis: Long): Verdict = when {
        alarmMillis > nowMillis -> Verdict.UPCOMING
        nowMillis - alarmMillis <= LATE_RING_GRACE_MILLIS -> Verdict.RING_NOW
        else -> Verdict.MISSED
    }
}
