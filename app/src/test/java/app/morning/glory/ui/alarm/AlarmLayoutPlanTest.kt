package app.morning.glory.ui.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmLayoutPlanTest {

    private fun plan(
        total: Int = 1000,
        indicator: Int = 40,
        clock: Int = 140,
        controls: Int = 200,
        indicatorGap: Int = 32,
        clockGap: Int = 16
    ) = planAlarmLayout(total, indicator, clock, controls, indicatorGap, clockGap)

    @Test
    fun roomyScreen_keepsTheClockFullSize() {
        assertEquals(1f, plan().clockScale, 0.0001f)
    }

    @Test
    fun roomyScreen_splitsTheFreeSpaceOneToHalfToThreeTenths() {
        // Fixed parts: 40 + 32 + 140 + 16 + 200 = 428, so 572 is free, shared 1 : 0.5 : 0.3.
        val p = plan()
        assertEquals(572f * 1.0f / 1.8f, p.indicatorTop.toFloat(), 1f)
        val middle = p.controlsTop - (p.clockTop + 140 + 16)
        assertEquals(572f * 0.5f / 1.8f, middle.toFloat(), 1f)
        val bottom = 1000 - (p.controlsTop + 200)
        assertEquals(572f * 0.3f / 1.8f, bottom.toFloat(), 1f)
    }

    @Test
    fun partsKeepTheirOrderAndGaps() {
        val p = plan()
        assertEquals(p.indicatorTop + 40 + 32, p.clockTop)
        assertTrue(p.controlsTop >= p.clockTop + 140 + 16)
    }

    @Test
    fun tallClock_shrinksToWhatIsLeftForIt() {
        // 800 - 40 - 32 - 16 - 200 = 512 left for a 600 tall clock.
        val p = plan(total = 800, clock = 600)
        assertEquals(512f / 600f, p.clockScale, 0.0001f)
        assertEquals(0, p.indicatorTop)
        assertEquals(72, p.clockTop)
        assertEquals(72 + 512 + 16, p.controlsTop)
        assertEquals(800, p.controlsTop + 200)
    }

    @Test
    fun everythingStaysInsideTheScreenWhenTheClockFitsAtItsMinimumSize() {
        for (total in 500..1200 step 50) {
            for (clock in listOf(0, 140, 300, 470, 700)) {
                val p = plan(total = total, clock = clock)
                val bottom = p.controlsTop + 200
                val fitsAtMinimum = 40 + 32 + clock * AlarmLayoutDefaults.MIN_CLOCK_SCALE + 16 + 200 <= total
                if (fitsAtMinimum) assertTrue("total=$total clock=$clock bottom=$bottom", bottom <= total + 1)
                assertTrue(p.indicatorTop >= 0)
            }
        }
    }

    @Test
    fun clockNeverShrinksBelowTheMinimum() {
        val p = plan(total = 300, clock = 600)
        assertEquals(AlarmLayoutDefaults.MIN_CLOCK_SCALE, p.clockScale, 0.0001f)
    }

    @Test
    fun clockNeverGrowsPastFullSize() {
        assertEquals(1f, plan(total = 5000, clock = 100).clockScale, 0.0001f)
    }

    @Test
    fun noClockAtAll_isFullSizeNotNaN() {
        val p = plan(clock = 0)
        assertEquals(1f, p.clockScale, 0.0001f)
        assertTrue(p.controlsTop > p.clockTop)
    }

    @Test
    fun theControlsAreNeverPushedOffTheBottomByALargeClock() {
        // The old column gave the buttons whatever was left over; here they always keep their height.
        // 880 - (40 + 32 + 16 + 222) leaves 570 for a clock that would like 700.
        val p = plan(total = 880, clock = 700, controls = 222)
        assertEquals(570f / 700f, p.clockScale, 0.0001f)
        assertEquals(880, p.controlsTop + 222)
    }
}
