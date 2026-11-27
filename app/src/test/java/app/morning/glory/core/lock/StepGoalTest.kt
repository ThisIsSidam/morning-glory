package app.morning.glory.core.lock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepGoalTest {

    @Test
    fun theLimitsAreTenToOneHundredWithThirtyAsTheDefault() {
        assertEquals(10, StepGoal.MIN)
        assertEquals(200, StepGoal.MAX)
        assertEquals(50, StepGoal.DEFAULT)
        assertTrue(StepGoal.DEFAULT in StepGoal.MIN..StepGoal.MAX)
    }

    @Test
    fun coerceKeepsAGoalWithinTheLimits() {
        assertEquals(10, StepGoal.coerce(-3))
        assertEquals(10, StepGoal.coerce(0))
        assertEquals(37, StepGoal.coerce(37))
        assertEquals(200, StepGoal.coerce(201))
    }

    @Test
    fun aMeasuredWalkIsUsedExactly() {
        // No rounding: 37 steps walked is a goal of 37.
        assertEquals(37, StepGoal.fromMeasured(37))
        assertEquals(42, StepGoal.fromMeasured(42))
        assertEquals(200, StepGoal.fromMeasured(200))
    }

    @Test
    fun aMeasuredWalkIsCappedAtTheMaximum() {
        assertEquals(200, StepGoal.fromMeasured(250))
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
        assertEquals("You walked 250 steps. Set to 200.", StepGoal.measuredSummary(250))
    }
}
