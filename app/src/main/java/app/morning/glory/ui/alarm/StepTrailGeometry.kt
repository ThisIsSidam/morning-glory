package app.morning.glory.ui.alarm

import kotlin.math.floor

/** One footprint of the trail: where it is, in trail units, and how far it is turned. */
data class TrailPrint(val x: Float, val y: Float, val rotationDegrees: Float, val isLeft: Boolean)

/**
 * The footprints of the step trail, in a drawing 96 units wide and 184 tall. The prints alternate
 * left and right down the column; with each step the whole column slides down by one print and a
 * new one appears at the top, so the trail looks like someone walking away from you.
 */
object StepTrailGeometry {
    const val WIDTH = 96f
    const val HEIGHT = 184f

    /** The distance between two prints, down the column. */
    const val PRINT_GAP = 26f

    private const val LEFT_X = 38f
    private const val RIGHT_X = 58f
    private const val LEFT_TURN = -6f
    private const val RIGHT_TURN = 6f

    /** The footprint shape, in units around its own centre: the ball of the foot and the heel. */
    const val SOLE_RX = 4.6f
    const val SOLE_RY = 6.6f
    const val SOLE_CY = -3.5f
    const val HEEL_RX = 3.4f
    const val HEEL_RY = 3.6f
    const val HEEL_CY = 6.6f

    private const val FIRST_SLOT = -2
    private const val LAST_SLOT = 8

    /**
     * The prints when the trail has advanced [phase] prints (one per step, fractions while it slides).
     * A print keeps its foot as it moves down, because the foot follows the whole steps taken.
     */
    fun prints(phase: Float): List<TrailPrint> {
        val whole = floor(phase).toInt()
        val fraction = phase - whole
        return (FIRST_SLOT..LAST_SLOT).map { slot ->
            val isLeft = (slot - whole).mod(2) == 0
            TrailPrint(
                x = if (isLeft) LEFT_X else RIGHT_X,
                y = PRINT_GAP * slot + PRINT_GAP + PRINT_GAP * fraction,
                rotationDegrees = if (isLeft) LEFT_TURN else RIGHT_TURN,
                isLeft = isLeft
            )
        }
    }

    /**
     * Where the count is centred, from the top of the trail (0) to its bottom (1): below the middle,
     * but with room under it for a faint tail of prints. The count and its "of N steps" line are
     * about a third of the trail tall.
     */
    const val COUNT_CENTRE = 0.62f

    /**
     * Opacity of the column at each offset (0 top to 1 bottom): in at the top, full down to the upper
     * middle, clear around the count at [COUNT_CENTRE], then a faint tail of prints below it that
     * fades out at the bottom.
     */
    val fadeStops: List<Pair<Float, Float>> = listOf(
        0f to 0f,
        0.08f to 1f,
        0.28f to 1f,
        0.44f to 0f,
        0.80f to 0f,
        0.90f to 0.6f,
        1f to 0f
    )

    /** The column's opacity at [offset] (0 top to 1 bottom), between the [fadeStops]. */
    fun fadeAt(offset: Float): Float {
        val at = offset.coerceIn(0f, 1f)
        val after = fadeStops.indexOfFirst { it.first >= at }
        if (after <= 0) return fadeStops.first().second
        val (x0, y0) = fadeStops[after - 1]
        val (x1, y1) = fadeStops[after]
        return y0 + (y1 - y0) * (at - x0) / (x1 - x0)
    }
}
