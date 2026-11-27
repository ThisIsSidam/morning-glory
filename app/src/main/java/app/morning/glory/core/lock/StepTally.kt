package app.morning.glory.core.lock

/**
 * Turns what a step sensor reports into a number of steps walked since the last [reset].
 *
 * A step detector reports one event per step ([onDetected]). A step counter reports the total since
 * the phone started ([onCounter]); the first total it gives is only where counting begins. Use one
 * kind of report per tally.
 */
class StepTally {
    var steps: Int = 0
        private set

    /** The counter total counting started from; null until the counter has reported once. */
    private var baseline: Float? = null
    private var lastTotal: Float? = null

    /** Steps walked before the counter last started again from zero (the phone restarted). */
    private var carried = 0

    fun onDetected(count: Int = 1) {
        if (count > 0) steps += count
    }

    fun onCounter(total: Float) {
        val previous = lastTotal
        if (baseline == null) {
            baseline = total
        } else if (previous != null && total < previous) {
            carried = steps
            baseline = 0f
        }
        steps = carried + (total - (baseline ?: total)).toInt().coerceAtLeast(0)
        lastTotal = total
    }

    /** Starts counting from zero again. */
    fun reset() {
        steps = 0
        carried = 0
        baseline = lastTotal
    }
}
