package app.morning.glory.ui.onboarding

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockGeometryTest {

    private val eps = 0.001f

    @Test
    fun hourHand_at0658() =
        assertEquals(209f, hourHandAngle(LocalTime.of(6, 58)), eps)

    @Test
    fun hourHand_atMidnightAndNoonIsZero() {
        assertEquals(0f, hourHandAngle(LocalTime.of(0, 0)), eps)
        assertEquals(0f, hourHandAngle(LocalTime.of(12, 0)), eps)
    }

    @Test
    fun hourHand_creepsWithMinutesAndSeconds() =
        assertEquals(105.25f, hourHandAngle(LocalTime.of(15, 30, 30)), eps)

    @Test
    fun minuteHand_at0658() =
        assertEquals(348f, minuteHandAngle(LocalTime.of(6, 58)), eps)

    @Test
    fun minuteHand_at153030() =
        assertEquals(183f, minuteHandAngle(LocalTime.of(15, 30, 30)), eps)

    @Test
    fun secondHand_restsOnTheSecondAfterTheBounce() {
        assertEquals(180f, secondHandAngle(LocalTime.of(10, 0, 30, 300_000_000)), eps)
        assertEquals(174f, secondHandAngle(LocalTime.of(10, 0, 30)), eps)
    }

    @Test
    fun secondHand_isContinuousAcrossTheMinute() {
        val before = secondHandAngle(LocalTime.of(10, 0, 59, 999_000_000))
        val after = secondHandAngle(LocalTime.of(10, 1, 0))
        assertEquals(354f, before, eps)
        assertEquals(-6f, after, eps)
        assertEquals(before, (after + 360f) % 360f, eps)
    }

    @Test
    fun tickBounce_startsOneStepBehind() =
        assertEquals(-6f, tickBounce(0f), eps)

    @Test
    fun tickBounce_overshootsThenSettles() {
        assertEquals(1.8f, tickBounce(0.12f), eps)
        assertEquals(0f, tickBounce(0.30f), eps)
        assertEquals(0f, tickBounce(0.5f), eps)
        assertEquals(0f, tickBounce(1f), eps)
        val between = tickBounce(0.2f)
        assertTrue(between > 0f && between < 1.8f)
    }

    @Test
    fun tickBounce_risesFastAtFirst() {
        assertTrue(-6f < tickBounce(0.03f))
        assertTrue(tickBounce(0.03f) < tickBounce(0.06f))
        assertTrue(tickBounce(0.06f) < 1.8f)
    }

    @Test
    fun tickBounce_clampsItsInput() {
        assertEquals(-6f, tickBounce(-1f), eps)
        assertEquals(0f, tickBounce(2f), eps)
    }

    @Test
    fun majorTicks_areEveryFifth() {
        assertTrue(isMajorTick(0))
        assertTrue(isMajorTick(55))
        assertFalse(isMajorTick(1))
        assertFalse(isMajorTick(59))
    }

    @Test
    fun placement_onATypicalPhone() {
        val p = clockPlacement(360f, 800f)
        assertEquals(187.2f, p.radius, eps)
        assertEquals(313.2f, p.centerX, eps)
        assertEquals(240f, p.centerY, eps)
    }

    @Test
    fun placement_staysAboveTheTextClearOfTheLogoAndCutByTheRightEdge() {
        val logoRight = 8f + 78f
        val sizes = listOf(360f to 800f, 320f to 480f, 800f to 360f, 1280f to 800f, 200f to 200f)
        for ((width, height) in sizes) {
            val p = clockPlacement(width, height)
            assertTrue("$width x $height: clock reaches too far down", p.centerY + p.radius <= 0.56f * height)
            assertTrue("$width x $height: dial is not cut by the right edge", p.centerX > width - p.radius)
            assertTrue("$width x $height: dial overlaps the logo", p.centerX - p.radius >= logoRight)
        }
    }

    @Test
    fun placement_isMuchBiggerThanBefore() {
        assertTrue(clockPlacement(360f, 800f).radius > 170f)
    }
}
