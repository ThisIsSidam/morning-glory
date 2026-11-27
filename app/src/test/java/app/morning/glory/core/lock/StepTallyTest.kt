package app.morning.glory.core.lock

import org.junit.Assert.assertEquals
import org.junit.Test

class StepTallyTest {

    @Test
    fun aDetectorAddsOneStepPerEvent() {
        val tally = StepTally()
        repeat(7) { tally.onDetected() }
        assertEquals(7, tally.steps)
        tally.onDetected(3)
        assertEquals(10, tally.steps)
    }

    @Test
    fun aDetectorIgnoresNonsenseCounts() {
        val tally = StepTally()
        tally.onDetected(0)
        tally.onDetected(-4)
        assertEquals(0, tally.steps)
    }

    @Test
    fun aCountersFirstTotalIsOnlyWhereCountingBegins() {
        val tally = StepTally()
        tally.onCounter(12_345f)
        assertEquals(0, tally.steps)
        tally.onCounter(12_352f)
        assertEquals(7, tally.steps)
        tally.onCounter(12_375f)
        assertEquals(30, tally.steps)
    }

    @Test
    fun aCounterThatRepeatsItsTotalAddsNothing() {
        val tally = StepTally()
        tally.onCounter(100f)
        tally.onCounter(110f)
        tally.onCounter(110f)
        assertEquals(10, tally.steps)
    }

    @Test
    fun resetStartsFromZeroAtTheLatestTotal() {
        val tally = StepTally()
        tally.onCounter(500f)
        tally.onCounter(520f)
        tally.reset()
        assertEquals(0, tally.steps)
        tally.onCounter(525f)
        assertEquals(5, tally.steps)
    }

    @Test
    fun resetBeforeAnyReportWaitsForTheFirstTotal() {
        val tally = StepTally()
        tally.reset()
        tally.onCounter(9_000f)
        assertEquals(0, tally.steps)
        tally.onCounter(9_004f)
        assertEquals(4, tally.steps)
    }

    @Test
    fun resetClearsDetectedStepsToo() {
        val tally = StepTally()
        repeat(12) { tally.onDetected() }
        tally.reset()
        assertEquals(0, tally.steps)
        tally.onDetected()
        assertEquals(1, tally.steps)
    }

    @Test
    fun aCounterThatStartsAgainFromZeroKeepsTheStepsAlreadyWalked() {
        // The phone restarted mid-walk: the total began again, so what was walked is carried over.
        val tally = StepTally()
        tally.onCounter(8_000f)
        tally.onCounter(8_020f)
        assertEquals(20, tally.steps)
        tally.onCounter(5f)
        assertEquals(25, tally.steps)
        tally.onCounter(12f)
        assertEquals(32, tally.steps)
    }
}
