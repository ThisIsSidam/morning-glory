package app.morning.glory.ui.alarm

import app.morning.glory.core.splash.BloomMotion
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepsRouteGeometryTest {

    @Test
    fun theRouteEndsAtTheEdgeOfTheLogo() {
        val end = StepsRouteGeometry.end
        val logo = StepsRouteGeometry.logoCentre
        val distance = hypot(end.x - logo.x, end.y - logo.y)
        assertTrue("the route reaches the flower: $distance", distance <= StepsRouteGeometry.LOGO_RADIUS + 4f)
        assertTrue(distance >= StepsRouteGeometry.LOGO_RADIUS * 0.8f)
    }

    @Test
    fun theWholeDrawingFitsInsideItsFrame() {
        val points = listOf(StepsRouteGeometry.start, StepsRouteGeometry.pillCentre) + StepsRouteGeometry.curves.flatten()
        for (p in points) {
            assertTrue("$p", p.x in 0f..StepsRouteGeometry.WIDTH && p.y in 0f..StepsRouteGeometry.HEIGHT)
        }
        val logo = StepsRouteGeometry.logoCentre
        val r = StepsRouteGeometry.LOGO_RADIUS * (1f + 0.04f)
        assertTrue(logo.x - r >= 0f && logo.x + r <= StepsRouteGeometry.WIDTH)
        assertTrue(logo.y - r >= 0f)
    }

    @Test
    fun theGoalPillSitsUnderTheLogoWithoutTouchingIt() {
        assertEquals(StepsRouteGeometry.logoCentre.x, StepsRouteGeometry.pillCentre.x, 0f)
        assertTrue(StepsRouteGeometry.pillCentre.y - 10f > StepsRouteGeometry.logoCentre.y + StepsRouteGeometry.LOGO_RADIUS * 1.04f)
    }

    @Test
    fun theLogoBloomsAsTheSplashDoesScrubbedByTheWalk() {
        assertEquals(0f, StepsRouteGeometry.bloomMillis(0f), 0f)
        assertEquals(BloomMotion.DURATION_MILLIS.toFloat(), StepsRouteGeometry.bloomMillis(1f), 0f)
        assertEquals(BloomMotion.DURATION_MILLIS / 2f, StepsRouteGeometry.bloomMillis(0.5f), 0.001f)
        // Never outside the motion, whatever the progress is rounded to.
        assertEquals(0f, StepsRouteGeometry.bloomMillis(-0.2f), 0f)
        assertEquals(BloomMotion.DURATION_MILLIS.toFloat(), StepsRouteGeometry.bloomMillis(1.4f), 0f)
    }

    @Test
    fun noWedgeHasOpenedBeforeTheFirstStepAndAllHaveBeforeTheGoal() {
        for (k in 0 until 6) assertEquals(0f, BloomMotion.wedge(k, StepsRouteGeometry.bloomMillis(0f)).scale, 0f)
        for (k in 0 until 6) assertEquals(1f, BloomMotion.wedge(k, StepsRouteGeometry.bloomMillis(1f)).scale, 0.001f)
    }

    @Test
    fun theGlowGrowsOnlyOverTheLastPartOfTheWalk() {
        assertEquals(0f, StepsRouteGeometry.haloAlpha(0.3f), 0f)
        assertEquals(0f, StepsRouteGeometry.haloAlpha(0.55f), 0f)
        assertTrue(StepsRouteGeometry.haloAlpha(0.8f) > 0f)
        assertEquals(StepsRouteGeometry.HALO_ALPHA, StepsRouteGeometry.haloAlpha(1f), 0.0001f)
    }

    @Test
    fun theCometTailFadesAndShrinksAndNeverGoesBeforeTheStart() {
        val alphas = (0 until StepsRouteGeometry.TAIL_DOTS).map { StepsRouteGeometry.tailAlpha(it) }
        assertEquals(alphas.sortedDescending(), alphas)
        val radii = (0 until StepsRouteGeometry.TAIL_DOTS).map { StepsRouteGeometry.tailRadius(it) }
        assertEquals(radii.sortedDescending(), radii)
        assertTrue(radii.all { it > 0f })
        assertEquals(0f, StepsRouteGeometry.tailProgress(0.01f, 6), 0f)
    }

    @Test
    fun theFlowerBreathesAroundItsSize() {
        val sizes = (0..64).map { StepsRouteGeometry.breath(it * 100f) }
        assertTrue(sizes.all { it in 0.95f..1.05f })
        assertTrue(sizes.max() > 1.03f && sizes.min() < 0.97f)
    }

    @Test
    fun effectsStartVisibleAndFinishInvisible() {
        assertEquals(0.8f, StepsRouteFx.ringAlpha(0f), 0f)
        assertEquals(0f, StepsRouteFx.ringAlpha(1f), 0f)
        assertEquals(0f, StepsRouteFx.speckAlpha(1f), 0f)
        assertEquals(6f, StepsRouteFx.ringRadius(6f, 22f, 0f), 0f)
        assertEquals(22f, StepsRouteFx.ringRadius(6f, 22f, 1f), 0.001f)
        assertEquals(0f, StepsRouteFx.speckDistance(20f, 0f), 0f)
        assertEquals(20f, StepsRouteFx.speckDistance(20f, 1f), 0.001f)
    }

    @Test
    fun effectsSlowDownAsTheyEnd() {
        val firstHalf = StepsRouteFx.easeOut(0.5f) - StepsRouteFx.easeOut(0f)
        val lastHalf = StepsRouteFx.easeOut(1f) - StepsRouteFx.easeOut(0.5f)
        assertTrue(firstHalf > lastHalf)
        assertEquals(1f, StepsRouteFx.easeOut(3f), 0f)
    }

    @Test
    fun motesAreInvisibleAtBothEndsOfTheirJourneyAndEveryColumnIsOnScreen() {
        assertEquals(0f, MoteMotion.alpha(0f), 0f)
        assertEquals(0f, MoteMotion.alpha(1f), 0f)
        assertTrue(MoteMotion.alpha(0.5f) in 0.2f..0.4f)
        for (i in 0 until MoteMotion.COUNT) assertTrue(MoteMotion.column(i) in 0f..1f)
    }

    @Test
    fun aMoteJourneyRepeatsAndStaysBetweenZeroAndOne() {
        for (i in 0 until MoteMotion.COUNT) {
            for (millis in listOf(0L, 1L, 4_321L, 99_999L)) {
                assertTrue(MoteMotion.journey(i, millis) in 0f..1f)
            }
        }
        assertFalse(MoteMotion.journey(0, 0L) == MoteMotion.journey(3, 0L))
    }
}
