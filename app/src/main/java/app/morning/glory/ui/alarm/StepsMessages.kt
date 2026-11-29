package app.morning.glory.ui.alarm

import kotlin.math.roundToInt

/** A line under the Measure sheet's route, and whether it is one of the jokes for very long walks. */
data class MeasureHint(val text: String, val easterEgg: Boolean)

/**
 * What the Steps screens say instead of a count. The alarm's lines follow the share of the goal walked,
 * so they fit any goal; the Measure sheet's follow the steps walked, because that walk has no end.
 * Pure text rules, so they can be tested without drawing anything.
 */
object StepsMessages {
    const val DONE = "Good morning"

    private const val OPENER = "Get up and walk to stop the alarm"

    /** From which share of the goal each line is said, once the first step is taken. */
    private val alarmStages: List<Pair<Float, String>> = listOf(
        0f to "That's it, keep your feet moving",
        0.2f to "Keep going",
        0.4f to "Nearly halfway",
        0.5f to "Over halfway",
        0.7f to "It's blooming",
        0.85f to "Almost there",
        0.95f to "Just a few more"
    )

    /** How much of the goal is walked, from 0 to 1. */
    fun progress(steps: Int, goal: Int): Float =
        if (goal <= 0) 0f else (steps.toFloat() / goal).coerceIn(0f, 1f)

    /** The alarm screen's line for [steps] of [goal], or [DONE] once the goal is reached. */
    fun alarm(steps: Int, goal: Int, done: Boolean): String {
        if (done) return DONE
        if (steps <= 0) return OPENER
        val share = progress(steps, goal)
        return alarmStages.last { share >= it.first }.second
    }

    private const val MEASURE_WAITING = "Start walking. We're counting."
    private const val MEASURE_EARLY = "Keep walking…"

    /** From which number of steps each Measure line is said; the jokes start at 105, well past any normal walk. */
    private val measureStages: List<Triple<Int, String, Boolean>> = listOf(
        10 to "Stop when you're where you want to be awake.",
        105 to "That's a long way from bed. Respect.",
        135 to "Are you walking to work?",
        165 to "Your bed has noticed you're gone.",
        210 to "This is no longer a morning routine. It's cardio.",
        255 to "Fun fact: the alarm stops just as well if you stop here.",
        300 to "Is this a marathon? Please check where you're going.",
        375 to "Your step sensor's getting nervous. So are we.",
        480 to "We're out of jokes. Sit down and drink some water."
    ).map { (from, text) -> Triple(from, text, from >= EASTER_EGG_FROM) }

    /** The first step count that gets a joke instead of a plain hint. */
    const val EASTER_EGG_FROM = 105

    /** The line under the Measure sheet's route after [steps] steps. */
    fun measure(steps: Int): MeasureHint {
        if (steps <= 0) return MeasureHint(MEASURE_WAITING, easterEgg = false)
        val stage = measureStages.lastOrNull { steps >= it.first }
            ?: return MeasureHint(MEASURE_EARLY, easterEgg = false)
        return MeasureHint(stage.second, stage.third)
    }

    /** [steps] to the nearest 5, never less than 5: the number the Measure button says, since a counted walk is only roughly right. */
    fun aboutSteps(steps: Int): Int = ((steps / 5.0).roundToInt() * 5).coerceAtLeast(5)

    /** The Measure button's label: waits for [canUse], then names the walk roughly. */
    fun measureButton(steps: Int, canUse: Boolean): String =
        if (canUse) "Stop · about ${aboutSteps(steps)} steps" else "Stop and use steps"
}
