package app.morning.glory.core.lock

import app.morning.glory.core.utils.AlarmType
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmLockTest {

    private fun lock(
        mode: LockMode,
        type: AlarmType = AlarmType.SLEEP,
        code: String? = "kitchen-shelf",
        goal: Int = 30,
        steps: StepsAvailability = StepsAvailability.READY
    ) = AlarmLock.resolve(mode, type, code, goal, steps)

    @Test
    fun offIsAnOrdinaryStop() = assertEquals(AlarmLock.None, lock(LockMode.OFF))

    @Test
    fun qrNeedsASavedCode() {
        assertEquals(AlarmLock.Qr("kitchen-shelf"), lock(LockMode.QR))
        assertEquals(AlarmLock.None, lock(LockMode.QR, code = null))
        assertEquals(AlarmLock.None, lock(LockMode.QR, code = ""))
    }

    @Test
    fun stepsAskForTheGoal() {
        assertEquals(AlarmLock.Steps(45), lock(LockMode.STEPS, goal = 45))
    }

    @Test
    fun aSavedCodeDoesNotMatterInStepsMode() {
        assertEquals(AlarmLock.Steps(30), lock(LockMode.STEPS, code = "kitchen-shelf"))
    }

    @Test
    fun anOutOfRangeGoalIsBroughtIntoRange() {
        assertEquals(AlarmLock.Steps(10), lock(LockMode.STEPS, goal = 0))
        // A long measured walk is kept; only nonsense is brought down to the guard.
        assertEquals(AlarmLock.Steps(999), lock(LockMode.STEPS, goal = 999))
        assertEquals(AlarmLock.Steps(StepGoal.MAX), lock(LockMode.STEPS, goal = 1_000_000))
    }

    @Test
    fun stepsThatCannotBeCountedNeverTrapTheUser() {
        assertEquals(
            AlarmLock.StepsUnavailable(StepsAvailability.NO_PERMISSION),
            lock(LockMode.STEPS, steps = StepsAvailability.NO_PERMISSION)
        )
        assertEquals(
            AlarmLock.StepsUnavailable(StepsAvailability.NO_SENSOR),
            lock(LockMode.STEPS, steps = StepsAvailability.NO_SENSOR)
        )
    }

    @Test
    fun theStepsAvailabilityDoesNotMatterForOtherModes() {
        assertEquals(AlarmLock.None, lock(LockMode.OFF, steps = StepsAvailability.NO_SENSOR))
        assertEquals(AlarmLock.Qr("kitchen-shelf"), lock(LockMode.QR, steps = StepsAvailability.NO_PERMISSION))
    }

    @Test
    fun napAlarmsAreNeverLocked() {
        for (mode in LockMode.entries) {
            assertEquals("$mode", AlarmLock.None, lock(mode, type = AlarmType.NAP))
        }
        assertEquals(AlarmLock.None, lock(LockMode.STEPS, type = AlarmType.NAP, steps = StepsAvailability.NO_SENSOR))
    }
}
