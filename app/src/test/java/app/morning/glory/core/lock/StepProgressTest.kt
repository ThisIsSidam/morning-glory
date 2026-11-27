package app.morning.glory.core.lock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepProgressTest {

    @Test
    fun startsAtNothing() {
        val progress = StepProgress()
        assertEquals(0, progress.steps.value)
        assertFalse(progress.failed.value)
        assertFalse(progress.goalReached.value)
    }

    @Test
    fun followsTheWalk() {
        val progress = StepProgress()
        progress.update(12)
        assertEquals(12, progress.steps.value)
        progress.reach()
        assertTrue(progress.goalReached.value)
    }

    @Test
    fun aFailureIsRemembered() {
        val progress = StepProgress()
        progress.fail()
        assertTrue(progress.failed.value)
    }

    @Test
    fun resetForgetsTheLastWalk() {
        val progress = StepProgress()
        progress.update(30)
        progress.reach()
        progress.fail()
        progress.reset()
        assertEquals(0, progress.steps.value)
        assertFalse(progress.failed.value)
        assertFalse(progress.goalReached.value)
    }
}
