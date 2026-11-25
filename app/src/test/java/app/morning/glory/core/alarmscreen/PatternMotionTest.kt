package app.morning.glory.core.alarmscreen

import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternMotionTest {

    // ---- the shared clock

    @Test
    fun loop_runsFromZeroUpToOneAndWraps() {
        assertEquals(0f, PatternMotion.loop(0, 8_000), 0.0001f)
        assertEquals(0.25f, PatternMotion.loop(2_000, 8_000), 0.0001f)
        assertEquals(0.5f, PatternMotion.loop(4_000, 8_000), 0.0001f)
        assertEquals(0f, PatternMotion.loop(8_000, 8_000), 0.0001f)
        assertEquals(0.25f, PatternMotion.loop(10_000, 8_000), 0.0001f)
    }

    @Test
    fun loop_staysInsideZeroToOneForAnyTime() {
        for (millis in listOf(-9_000L, -1L, 0L, 1L, 7_999L, 8_001L, 3_600_000L, Long.MAX_VALUE / 2)) {
            val value = PatternMotion.loop(millis, 8_000)
            assertTrue("$millis -> $value", value >= 0f && value < 1f)
        }
    }

    @Test
    fun loop_withNoPeriodDoesNotMove() {
        assertEquals(0f, PatternMotion.loop(5_000, 0), 0f)
        assertEquals(0f, PatternMotion.loop(5_000, -3), 0f)
    }

    @Test
    fun frameStep_roundsDownToWholeSteps() {
        assertEquals(0L, PatternMotion.frameStep(0, 33))
        assertEquals(0L, PatternMotion.frameStep(32, 33))
        assertEquals(33L, PatternMotion.frameStep(33, 33))
        assertEquals(66L, PatternMotion.frameStep(70, 33))
        assertEquals(990L, PatternMotion.frameStep(1_000, 33))
    }

    @Test
    fun frameStep_withNoStepIsUnchanged() {
        assertEquals(1_234L, PatternMotion.frameStep(1_234, 0))
    }

    // ---- blooms

    @Test
    fun bloomSpin_startsAtRest() {
        for (index in 0..5) assertEquals(0f, PatternMotion.bloomSpin(index, 0), 0.0001f)
    }

    @Test
    fun bloomSpin_neighboursTurnOppositeWays() {
        val quarter = PatternMotion.BLOOM_TURN_MILLIS / 4
        assertEquals(90f, PatternMotion.bloomSpin(0, quarter), 0.01f)
        assertEquals(-90f, PatternMotion.bloomSpin(1, quarter), 0.01f)
        assertEquals(90f, PatternMotion.bloomSpin(2, quarter), 0.01f)
    }

    @Test
    fun bloomSpin_comesBackToRestAfterOneTurn() {
        for (index in 0..3) {
            assertEquals(0f, PatternMotion.bloomSpin(index, PatternMotion.BLOOM_TURN_MILLIS), 0.01f)
        }
    }

    // ---- dots

    @Test
    fun dotGlow_neverFadesAwayAndNeverExceedsFull() {
        for (millis in 0L..PatternMotion.DOT_WAVE_MILLIS step 250L) {
            for (offset in listOf(0f, 0.3f, 1f, 7.7f, -2.4f)) {
                val glow = PatternMotion.dotGlow(offset, millis)
                assertTrue("$offset @ $millis -> $glow", glow >= PatternMotion.DOT_GLOW_MIN - 0.0001f && glow <= 1.0001f)
            }
        }
    }

    @Test
    fun dotGlow_repeatsEveryWavePeriod() {
        for (offset in listOf(0f, 0.37f, 2.9f)) {
            assertEquals(
                PatternMotion.dotGlow(offset, 1_300),
                PatternMotion.dotGlow(offset, 1_300 + PatternMotion.DOT_WAVE_MILLIS),
                0.001f
            )
        }
    }

    @Test
    fun dotGlow_isAWaveAcrossTheScreenNotOneBlink() {
        val glows = (0..10).map { PatternMotion.dotGlow(it * 0.1f, 500) }
        assertTrue("dots at different places must differ", glows.max() - glows.min() > 0.1f)
        assertNotEquals(PatternMotion.dotGlow(0f, 0), PatternMotion.dotGlow(0f, PatternMotion.DOT_WAVE_MILLIS / 4))
    }

    // ---- waves

    @Test
    fun wavePhase_startsAtZero() {
        for (layer in 0..4) assertEquals(0f, PatternMotion.wavePhase(layer, 0), 0.0001f)
    }

    @Test
    fun wavePhase_loopsSeamlesslyOverItsOwnPeriod() {
        for (layer in 0..4) {
            val period = PatternMotion.wavePeriodMillis(layer)
            val before = sin(PatternMotion.wavePhase(layer, 0) + 1.2f)
            val after = sin(PatternMotion.wavePhase(layer, period) + 1.2f)
            assertEquals("layer $layer", before, after, 0.0001f)
        }
    }

    @Test
    fun wavePhase_layersDriftOppositeWaysAtTheirOwnPace() {
        val early = 500L
        assertTrue(PatternMotion.wavePhase(0, early) > 0f)
        assertTrue(PatternMotion.wavePhase(1, early) < 0f)
        assertTrue(PatternMotion.wavePhase(2, early) > 0f)
        val periods = (0..4).map { PatternMotion.wavePeriodMillis(it) }
        assertEquals("no two layers may move in lockstep", periods.size, periods.toSet().size)
    }

    // ---- rings

    @Test
    fun ringFraction_rangesFromTheCentreToTheEdge() {
        val count = 8
        for (millis in 0L..PatternMotion.RING_MILLIS step 500L) {
            val fractions = List(count) { PatternMotion.ringFraction(it, count, millis) }
            assertTrue(fractions.all { it >= 0f && it < 1f })
            assertTrue("rings stay in order", fractions.zipWithNext().all { (a, b) -> a < b })
        }
    }

    @Test
    fun ringFraction_endsOneStepOutwardSoTheLoopIsSeamless() {
        val count = 8
        val almost = PatternMotion.RING_MILLIS - 1
        for (index in 0 until count) {
            assertEquals((index + 1f) / count, PatternMotion.ringFraction(index, count, almost), 0.01f)
        }
        assertEquals(0f, PatternMotion.ringFraction(0, count, 0), 0.0001f)
    }

    @Test
    fun ringAlpha_isInvisibleWhereARingIsBornAndWhereItLeaves() {
        val count = 8
        assertEquals(0f, PatternMotion.ringAlpha(0f, count), 0.0001f)
        assertEquals(0f, PatternMotion.ringAlpha(1f, count), 0.0001f)
    }

    @Test
    fun ringAlpha_fadesInThenFadesOutAndNeverExceedsOne() {
        val count = 8
        assertTrue(PatternMotion.ringAlpha(1f / count, count) > PatternMotion.ringAlpha(0.02f, count))
        var previous = PatternMotion.ringAlpha(1f / count, count)
        var f = 1f / count
        while (f <= 1f) {
            val alpha = PatternMotion.ringAlpha(f, count)
            assertTrue("$f -> $alpha", alpha in 0f..1f)
            assertTrue("alpha must fall steadily once faded in ($f)", alpha <= previous + 0.0001f)
            previous = alpha
            f += 0.05f
        }
    }

    @Test
    fun ringsPaceIsGentle() {
        assertTrue(PatternMotion.RING_MILLIS >= 6_000)
        assertTrue(PatternMotion.BLOOM_TURN_MILLIS >= 30_000)
        assertTrue(PatternMotion.wavePeriodMillis(0) >= 10_000)
    }
}
