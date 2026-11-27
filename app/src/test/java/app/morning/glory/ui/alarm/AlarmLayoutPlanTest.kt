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

    // ---- the optional middle part (the step trail, a note)

    private fun withMiddle(
        total: Int = 1000,
        clock: Int = 140,
        middle: Int = 250,
        controls: Int = 60,
        gap: Int = 24
    ) = planAlarmLayout(total, 40, clock, controls, 32, 16, middleHeight = middle, middleGap = gap)

    @Test
    fun noMiddlePart_leavesTheOldPlanUntouched() {
        val old = plan()
        val none = planAlarmLayout(1000, 40, 140, 200, 32, 16, middleHeight = 0, middleGap = 24)
        assertEquals(old.controlsTop, none.controlsTop)
        assertEquals(old.clockTop, none.clockTop)
        assertEquals(old.clockScale, none.clockScale, 0.0001f)
    }

    @Test
    fun theMiddlePartSitsBetweenTheClockAndTheControlsWithItsGaps() {
        val p = withMiddle()
        val clockBottom = p.clockTop + 140
        assertTrue(p.middleTop >= clockBottom + 16 + 24)
        assertTrue(p.middleTop + 250 + 24 <= p.controlsTop)
    }

    @Test
    fun theMiddlePartIsCentredBetweenTheClockAndTheControls() {
        val p = withMiddle()
        val above = p.middleTop - (p.clockTop + 140 + 16)
        val below = p.controlsTop - (p.middleTop + 250)
        assertEquals(above.toFloat(), below.toFloat(), 1f)
    }

    @Test
    fun aMiddlePartMakesTheClockShrinkOnAShortScreen() {
        // 600 - (40 + 32 + 16 + 60 + 250 + 48) = 154 left for a 300 tall clock.
        val p = withMiddle(total = 600, clock = 300)
        assertEquals(154f / 300f, p.clockScale, 0.0001f)
        assertEquals(600, p.controlsTop + 60)
    }

    @Test
    fun theControlsKeepTheirHeightWithAMiddlePartToo() {
        for (total in 600..1200 step 50) {
            val p = withMiddle(total = total)
            assertTrue("total=$total", p.controlsTop + 60 <= total + 1)
            assertTrue(p.middleTop >= p.clockTop)
        }
    }
}
