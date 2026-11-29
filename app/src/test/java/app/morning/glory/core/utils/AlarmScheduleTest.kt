package app.morning.glory.core.utils

import java.time.LocalTime
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmScheduleTest {

    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Int = 0, zone: String = "UTC"): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone(zone)).apply {
            clear()
            set(y, mo - 1, d, h, mi, s)
        }

    private fun Calendar.hm() = "%02d:%02d".format(get(Calendar.HOUR_OF_DAY), get(Calendar.MINUTE))
    private fun Calendar.day() = get(Calendar.DAY_OF_MONTH)

    @Test
    fun theNextOccurrenceIsTodayWhenTheTimeIsStillAhead() {
        val next = AlarmSchedule.nextDaily(at(2026, 11, 28, 6, 0), LocalTime.of(7, 0))
        assertEquals(28, next.day())
        assertEquals("07:00", next.hm())
    }

    @Test
    fun theNextOccurrenceIsTomorrowWhenTheAlarmIsRingingNow() {
        // The receiver sets tomorrow's alarm at the moment today's rings.
        val next = AlarmSchedule.nextDaily(at(2026, 11, 28, 7, 0, 0), LocalTime.of(7, 0))
        assertEquals(29, next.day())
        assertEquals("07:00", next.hm())
    }

    @Test
    fun aSnoozedRingStillSchedulesTomorrowNotToday() {
        val next = AlarmSchedule.nextDaily(at(2026, 11, 28, 7, 20), LocalTime.of(7, 0))
        assertEquals(29, next.day())
    }

    @Test
    fun anAlarmJustBeforeMidnightRungAfterMidnightIsNotPushedAnExtraDay() {
        // The old "today at that time, plus 24 hours" arithmetic gave the 30th here.
        val next = AlarmSchedule.nextDaily(at(2026, 11, 29, 0, 10), LocalTime.of(23, 55))
        assertEquals(29, next.day())
        assertEquals("23:55", next.hm())
    }

    @Test
    fun theWallClockTimeSurvivesTheDaylightSavingChange() {
        // Europe/London goes back an hour on 2026-10-25; 24 hours after 07:00 would be 06:00.
        val now = at(2026, 10, 24, 7, 0, 0, "Europe/London")
        val next = AlarmSchedule.nextDaily(now, LocalTime.of(7, 0))
        assertEquals(25, next.day())
        assertEquals("07:00", next.hm())
    }

    @Test
    fun theInputIsNotChanged() {
        val now = at(2026, 11, 28, 7, 0)
        val before = now.timeInMillis
        AlarmSchedule.nextDaily(now, LocalTime.of(7, 0))
        assertEquals(before, now.timeInMillis)
    }

    @Test
    fun judgeSeparatesUpcomingJustDueAndMissed() {
        val now = 1_000_000_000L
        assertEquals(AlarmSchedule.Verdict.UPCOMING, AlarmSchedule.judge(now + 1, now))
        assertEquals(AlarmSchedule.Verdict.RING_NOW, AlarmSchedule.judge(now, now))
        assertEquals(
            AlarmSchedule.Verdict.RING_NOW,
            AlarmSchedule.judge(now - AlarmSchedule.LATE_RING_GRACE_MILLIS, now)
        )
        assertEquals(
            AlarmSchedule.Verdict.MISSED,
            AlarmSchedule.judge(now - AlarmSchedule.LATE_RING_GRACE_MILLIS - 1, now)
        )
    }
}
