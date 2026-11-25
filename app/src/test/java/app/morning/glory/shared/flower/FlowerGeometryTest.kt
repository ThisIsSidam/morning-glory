package app.morning.glory.shared.flower

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlowerGeometryTest {

    private val eps = 0.001f

    @Test
    fun hasSixPetalsSixtyDegreesApart() {
        val angles = FlowerGeometry.petalAngles(0f)
        assertEquals(6, angles.size)
        assertEquals(listOf(0f, 60f, 120f, 180f, 240f, 300f), angles)
    }

    @Test
    fun petalAnglesFollowTheRotation() {
        assertEquals(listOf(10f, 70f, 130f, 190f, 250f, 310f), FlowerGeometry.petalAngles(10f))
    }

    @Test
    fun outerPetalTipsReachTheOuterRadius() =
        assertEquals(1f, FlowerGeometry.outer.tip, eps)

    @Test
    fun petalsStartNearTheCentreAndAreLongerThanWide() {
        val outer = FlowerGeometry.outer
        assertTrue("petal base must start at the hub, not past it", outer.centreDistance - outer.radiusAlong > 0f)
        assertTrue(outer.radiusAlong > outer.radiusAcross)
    }

    @Test
    fun innerPetalsAreTheOuterOnesScaledDown() {
        val outer = FlowerGeometry.outer
        val inner = FlowerGeometry.inner
        assertEquals(outer.centreDistance * FlowerGeometry.INNER_SCALE, inner.centreDistance, eps)
        assertEquals(outer.radiusAlong * FlowerGeometry.INNER_SCALE, inner.radiusAlong, eps)
        assertEquals(outer.radiusAcross * FlowerGeometry.INNER_SCALE, inner.radiusAcross, eps)
        assertEquals(0.52f, FlowerGeometry.INNER_SCALE, eps)
    }

    @Test
    fun hubSitsInsideTheInnerPetals() =
        assertTrue(FlowerGeometry.HUB_RADIUS < FlowerGeometry.inner.centreDistance)

    @Test
    fun slowRotationStartsAtZeroAndTurnsOnceInTwoMinutes() {
        assertEquals(0f, FlowerGeometry.slowRotation(0), eps)
        assertEquals(180f, FlowerGeometry.slowRotation(60_000), eps)
        assertEquals(0f, FlowerGeometry.slowRotation(120_000), eps)
        assertEquals(90f, FlowerGeometry.slowRotation(150_000), eps)
    }

    @Test
    fun slowRotationIsSlowEnoughToBeCalm() {
        // Three degrees a second at most: a full turn takes two minutes.
        val perSecond = FlowerGeometry.slowRotation(1_000) - FlowerGeometry.slowRotation(0)
        assertTrue(perSecond in 0f..3.5f)
    }

    @Test
    fun slowRotationIsContinuousAcrossTheWrap() {
        val justBefore = FlowerGeometry.slowRotation(119_999)
        assertEquals(360f, justBefore, 0.05f)
        assertEquals(0f, FlowerGeometry.slowRotation(120_000), eps)
    }

    @Test
    fun slowRotationIsMonotonicWithinATurn() {
        var last = -1f
        for (ms in 0L until 120_000L step 5_000L) {
            val now = FlowerGeometry.slowRotation(ms)
            assertTrue(now > last)
            last = now
        }
    }

    @Test
    fun innerRingTurnsTheOtherWay() {
        assertEquals(0f, FlowerGeometry.innerCounterRotation(0), eps)
        assertEquals(-45f, FlowerGeometry.innerCounterRotation(15_000), eps)
        assertEquals(-FlowerGeometry.slowRotation(33_000), FlowerGeometry.innerCounterRotation(33_000), eps)
    }

    @Test
    fun negativeTimeDoesNotProduceNegativeTurns() {
        assertTrue(FlowerGeometry.slowRotation(-5_000) in 0f..360f)
    }
}
