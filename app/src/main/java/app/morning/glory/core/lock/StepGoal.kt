package app.morning.glory.core.lock

import kotlin.math.roundToInt

/** Limits and wording for the number of steps the Steps lock asks for. */
object StepGoal {
    const val MIN = 10
    const val DEFAULT = 50

    /** How much the - and + buttons change the goal by. */
    const val STEP = 5

    /** The one-tap goals under the stepper. */
    val PRESETS = listOf(20, 50, 100, 150)

    /**
     * The most steps a goal can be. A walk measured on the phone is used as it was walked, however far,
     * so this is only a guard against a nonsense stored value, not a limit anyone should meet.
     */
    const val MAX = 10_000

    /** A walking step is about this long; only used to say roughly how far the goal is. */
    private const val METRES_PER_STEP = 0.7

    /** The smallest count "Measure the steps" will accept as a goal. */
    const val MIN_MEASURED = MIN

    fun coerce(steps: Int): Int = steps.coerceIn(MIN, MAX)

    /** The goal after pressing - or + ([direction] -1 or 1) on [goal]: [STEP] fewer or more, within the limits. */
    fun nudge(goal: Int, direction: Int): Int = coerce(goal + direction * STEP)

    /** The goal "Measure the steps" sets for a walk of [walked] steps: exactly that many, however far. */
    fun fromMeasured(walked: Int): Int = coerce(walked)

    /** Whether [walked] steps are enough to use as a goal. */
    fun canUseMeasured(walked: Int): Boolean = walked >= MIN_MEASURED

    /** The distance of [steps] to the nearest 5 m, never less than 5, e.g. 30 steps is "about 20 m". */
    fun approximateMetres(steps: Int): Int =
        ((steps * METRES_PER_STEP / 5.0).roundToInt() * 5).coerceAtLeast(5)

    /** The line shown after a measurement: "You walked 37 steps." plus what it was set to when that differs. */
    fun measuredSummary(walked: Int): String {
        val goal = fromMeasured(walked)
        return if (goal == walked) "You walked $walked steps." else "You walked $walked steps. Set to $goal."
    }
}
