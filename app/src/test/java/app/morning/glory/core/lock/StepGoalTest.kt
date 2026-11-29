package app.morning.glory.core.lock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepGoalTest {

    @Test
    fun theGoalStartsAtTenAndDefaultsToFifty() {
        assertEquals(10, StepGoal.MIN)
        assertEquals(50, StepGoal.DEFAULT)
        assertTrue(StepGoal.DEFAULT in StepGoal.MIN..StepGoal.MAX)
    }

    @Test
    fun theButtonsMoveByFiveWithinTheLimits() {
        assertEquals(55, StepGoal.nudge(50, 1))
        assertEquals(45, StepGoal.nudge(50, -1))
        assertEquals(10, StepGoal.nudge(12, -1))
        assertEquals(StepGoal.MAX, StepGoal.nudge(StepGoal.MAX - 2, 1))
        // A goal a long walk set above the presets still moves from where it is.
        assertEquals(425, StepGoal.nudge(420, 1))
    }

    @Test
    fun everyPresetIsAValidGoalAndTheDefaultIsOne() {
        assertTrue(StepGoal.PRESETS.all { it in StepGoal.MIN..StepGoal.MAX })
        assertTrue(StepGoal.DEFAULT in StepGoal.PRESETS)
    }

    @Test
    fun coerceKeepsAGoalWithinTheLimits() {
        assertEquals(10, StepGoal.coerce(-3))
        assertEquals(10, StepGoal.coerce(0))
        assertEquals(37, StepGoal.coerce(37))
        assertEquals(201, StepGoal.coerce(201))
        assertEquals(StepGoal.MAX, StepGoal.coerce(Int.MAX_VALUE))
    }

    @Test
    fun aMeasuredWalkIsUsedExactly() {
        // No rounding: 37 steps walked is a goal of 37.
        assertEquals(37, StepGoal.fromMeasured(37))
        assertEquals(42, StepGoal.fromMeasured(42))
        assertEquals(200, StepGoal.fromMeasured(200))
    }

    @Test
    fun aLongMeasuredWalkIsUsedAsWalkedNotCappedAtTheSlider() {
        assertEquals(250, StepGoal.fromMeasured(250))
        assertEquals(420, StepGoal.fromMeasured(420))
        assertEquals(10, StepGoal.fromMeasured(10))
    }

    @Test
    fun aWalkOfFewerThanTenStepsCannotBeUsed() {
        assertFalse(StepGoal.canUseMeasured(0))
        assertFalse(StepGoal.canUseMeasured(9))
        assertTrue(StepGoal.canUseMeasured(10))
        assertTrue(StepGoal.canUseMeasured(250))
    }

    @Test
    fun distanceIsToTheNearestFiveMetres() {
        assertEquals(5, StepGoal.approximateMetres(10))
        assertEquals(20, StepGoal.approximateMetres(30))
        assertEquals(25, StepGoal.approximateMetres(35))
        assertEquals(70, StepGoal.approximateMetres(100))
        assertEquals(140, StepGoal.approximateMetres(200))
    }

    @Test
    fun theSummaryNamesTheGoalOnlyWhenItDiffersFromTheWalk() {
        assertEquals("You walked 37 steps.", StepGoal.measuredSummary(37))
        assertEquals("You walked 420 steps.", StepGoal.measuredSummary(420))
        assertEquals("You walked 20000 steps. Set to 10000.", StepGoal.measuredSummary(20_000))
    }
}
