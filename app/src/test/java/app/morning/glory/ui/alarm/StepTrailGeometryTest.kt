package app.morning.glory.ui.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepTrailGeometryTest {

    private fun at(phase: Float) = StepTrailGeometry.prints(phase)

    @Test
    fun printsAlternateLeftAndRightDownTheColumn() {
        val sides = at(0f).map { it.isLeft }
        for (i in 1 until sides.size) assertTrue("print $i", sides[i] != sides[i - 1])
    }

    @Test
    fun printsAreOneGapApartAndGoDownTheScreen() {
        val ys = at(0f).map { it.y }
        for (i in 1 until ys.size) assertEquals(StepTrailGeometry.PRINT_GAP, ys[i] - ys[i - 1], 0.001f)
    }

    @Test
    fun theLeftFootIsLeftOfTheRightFootAndTheyTurnOppositeWays() {
        val prints = at(0f)
        val left = prints.first { it.isLeft }
        val right = prints.first { !it.isLeft }
        assertTrue(left.x < right.x)
        assertTrue(left.rotationDegrees < 0f && right.rotationDegrees > 0f)
    }

    @Test
    fun oneStepSlidesEveryPrintDownByOneGapAndEachKeepsItsFoot() {
        val before = at(3f)
        val after = at(4f)
        // The print that was in slot k is in slot k + 1 afterwards, on the same side.
        for (k in 0 until before.size - 1) {
            assertEquals(before[k].y + StepTrailGeometry.PRINT_GAP, after[k + 1].y, 0.001f)
            assertEquals(before[k].isLeft, after[k + 1].isLeft)
        }
    }

    @Test
    fun aFractionOfAStepSlidesTheColumnByThatFraction() {
        val still = at(5f)
        val half = at(5.5f)
        for (i in still.indices) {
            assertEquals(still[i].y + StepTrailGeometry.PRINT_GAP / 2, half[i].y, 0.001f)
            assertEquals(still[i].isLeft, half[i].isLeft)
        }
    }

    @Test
    fun theColumnLoopsEveryTwoStepsAndWorksForAnyPhase() {
        for (phase in listOf(0f, 1f, 2f, 37f, 100f)) {
            assertEquals(at(phase).map { it.isLeft }, at(phase + 2f).map { it.isLeft })
        }
    }

    @Test
    fun printsCoverTheWholeDrawingWithRoomAboveAndBelow() {
        for (phase in listOf(0f, 0.5f, 0.99f)) {
            val ys = at(phase).map { it.y }
            assertTrue(ys.min() <= 0f)
            assertTrue(ys.max() >= StepTrailGeometry.HEIGHT)
        }
    }

    @Test
    fun theFadeIsClearAtBothEndsAndAroundTheCount() {
        val stops = StepTrailGeometry.fadeStops
        assertEquals(0f, stops.first().second, 0f)
        assertEquals(0f, stops.last().second, 0f)
        assertEquals(0f, stops.first().first, 0f)
        assertEquals(1f, stops.last().first, 0f)
        assertEquals(stops.map { it.first }, stops.map { it.first }.sorted())
        // The count and its line are about a third of the trail tall, centred on COUNT_CENTRE.
        val half = 0.16f
        for (step in 0..10) {
            val offset = StepTrailGeometry.COUNT_CENTRE - half + 2 * half * step / 10
            assertEquals("offset $offset", 0f, StepTrailGeometry.fadeAt(offset), 0.0001f)
        }
    }

    @Test
    fun theCountSitsBelowTheMiddleWithRoomForPrintsUnderIt() {
        assertEquals(0.62f, StepTrailGeometry.COUNT_CENTRE, 0.0001f)
        assertTrue(StepTrailGeometry.COUNT_CENTRE > 0.5f && StepTrailGeometry.COUNT_CENTRE < 0.75f)
    }

    @Test
    fun aFaintTailOfPrintsShowsBelowTheCount() {
        val below = StepTrailGeometry.COUNT_CENTRE + 0.16f
        assertEquals(0f, StepTrailGeometry.fadeAt(below), 0.0001f)
        assertEquals(0.6f, StepTrailGeometry.fadeAt(0.90f), 0.0001f)
        assertTrue(StepTrailGeometry.fadeAt(0.85f) in 0.01f..0.59f)
        assertTrue("faint, never as strong as the top", StepTrailGeometry.fadeAt(0.90f) < 1f)
        assertEquals(0f, StepTrailGeometry.fadeAt(1f), 0.0001f)
    }

    @Test
    fun theFadeIsFullAtTheTopAndGoesOutBeforeTheCount() {
        assertEquals(1f, StepTrailGeometry.fadeAt(0.15f), 0.0001f)
        assertEquals(1f, StepTrailGeometry.fadeAt(0.28f), 0.0001f)
        assertEquals(0.5f, StepTrailGeometry.fadeAt(0.04f), 0.0001f)
        assertEquals(0.5f, StepTrailGeometry.fadeAt(0.36f), 0.0001f)
        assertEquals(0f, StepTrailGeometry.fadeAt(0.44f), 0.0001f)
        assertEquals(0f, StepTrailGeometry.fadeAt(-1f), 0f)
        assertEquals(0f, StepTrailGeometry.fadeAt(2f), 0f)
    }

    @Test
    fun trailStateFollowsTheStepsAndTheGoal() {
        assertEquals(TrailState.WAITING, TrailState.of(0, done = false))
        assertEquals(TrailState.WALKING, TrailState.of(1, done = false))
        assertEquals(TrailState.WALKING, TrailState.of(29, done = false))
        assertEquals(TrailState.DONE, TrailState.of(30, done = true))
        assertEquals(TrailState.DONE, TrailState.of(0, done = true))
    }
}
