package app.morning.glory.ui.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EndlessRouteGeometryTest {

    private val g = EndlessRouteGeometry

    @Test
    fun theDotStartsAtTheBedAndMovesTheSameDistanceForEveryStep() {
        assertEquals(g.START_X, g.headX(0f), 0f)
        assertEquals(g.PX_PER_STEP, g.headX(1f) - g.headX(0f), 0.0001f)
        assertEquals(g.headX(200f) - g.headX(100f), g.headX(1_000f) - g.headX(900f), 0.01f)
    }

    @Test
    fun theWorldStaysStillWhileTheDotWalksOutOfTheBedThenScrollsToKeepItAtOneSpot() {
        assertEquals(0f, g.scroll(0f), 0f)
        assertEquals(0f, g.scroll(10f), 0f)
        for (steps in listOf(50f, 120f, 400f, 5_000f)) {
            assertEquals("steps $steps", g.HEAD_X, g.headX(steps) + g.scroll(steps), 0.01f)
        }
    }

    @Test
    fun theDotIsAlwaysInsideTheFrame() {
        for (steps in listOf(0f, 10f, 34f, 35f, 80f, 1_000f)) {
            val x = g.headX(steps) + g.scroll(steps)
            assertTrue("steps $steps: $x", x in 0f..g.WIDTH)
        }
    }

    @Test
    fun theLineStaysInsideTheFrameVertically() {
        for (x in 0..6_000 step 3) {
            val y = g.waveY(x.toFloat())
            assertTrue("x=$x y=$y", y in 30f..g.HEIGHT - 30f)
        }
    }

    @Test
    fun onlyAStretchOfTheRouteBehindTheDotIsDrawn() {
        assertEquals(g.START_X, g.traceFrom(g.headX(10f)), 0f)
        assertEquals(g.headX(500f) - g.TRACE_LENGTH, g.traceFrom(g.headX(500f)), 0.001f)
    }

    @Test
    fun flowersGrowEveryStretchAboveAndBelowTheLineInTurnAndNeverBeforeTheStart() {
        val flowers = g.flowers(from = -200f, to = 700f)
        assertEquals(g.FIRST_FLOWER_X, flowers.first().x, 0f)
        assertTrue(flowers.zipWithNext().all { (a, b) -> b.x - a.x == g.FLOWER_SPACING })
        assertTrue(flowers[0].y > g.waveY(flowers[0].x))
        assertTrue(flowers[1].y < g.waveY(flowers[1].x))
        assertTrue(flowers.all { it.x <= 700f })
    }

    @Test
    fun flowersFarAlongTheRouteAreStillThereWhenTheViewScrollsToThem() {
        val scroll = g.scroll(600f)
        val flowers = g.flowers(from = -scroll, to = -scroll + g.WIDTH)
        assertTrue(flowers.isNotEmpty())
        assertTrue(flowers.all { it.x in -scroll..(-scroll + g.WIDTH) })
    }

    @Test
    fun theWaitingRippleGrowsAndFadesAndRepeats() {
        assertEquals(0.7f, g.rippleScale(0f), 0.0001f)
        assertTrue(g.rippleScale(1_000f) > g.rippleScale(100f))
        assertEquals(g.rippleScale(100f), g.rippleScale(100f + g.RIPPLE_MILLIS), 0.001f)
        assertTrue(g.rippleAlpha(1_000f) < g.rippleAlpha(100f))
    }
}
