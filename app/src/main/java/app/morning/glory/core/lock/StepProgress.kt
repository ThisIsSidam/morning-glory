package app.morning.glory.core.lock

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * How far the ringing alarm's step counting has got. The service that counts writes it and the alarm
 * screen reads it, so counting goes on while the screen is off and the screen catches up when it is
 * shown again.
 */
class StepProgress {
    private val stepCount = MutableStateFlow(0)
    private val failedFlag = MutableStateFlow(false)
    private val reachedFlag = MutableStateFlow(false)

    /** Steps walked since the alarm began to ring. */
    val steps: StateFlow<Int> = stepCount.asStateFlow()

    /** True when no step sensor could be started, so the alarm must fall back to a plain Stop. */
    val failed: StateFlow<Boolean> = failedFlag.asStateFlow()

    /** True once the goal was walked; the alarm is already silent and about to stop. */
    val goalReached: StateFlow<Boolean> = reachedFlag.asStateFlow()

    /** Forgets the last alarm's walk; called when a new alarm starts ringing. */
    fun reset() {
        stepCount.value = 0
        failedFlag.value = false
        reachedFlag.value = false
    }

    fun update(steps: Int) {
        stepCount.value = steps
    }

    fun fail() {
        failedFlag.value = true
    }

    fun reach() {
        reachedFlag.value = true
    }
}
