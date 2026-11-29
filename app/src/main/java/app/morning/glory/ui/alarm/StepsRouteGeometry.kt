package app.morning.glory.ui.alarm

import app.morning.glory.core.splash.BloomMotion
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/** A point of a drawing, in that drawing's units. */
data class Pt(val x: Float, val y: Float)

/**
 * The alarm's route, in a drawing 250 units wide and 170 tall: a winding line from a small ring to the
 * Morning Glory logo, which blooms as the walk gets closer. A dot travels the line.
 */
object StepsRouteGeometry {
    const val WIDTH = 250f
    const val HEIGHT = 170f

    val start = Pt(26f, 146f)

    /** The route's two cubic curves: each is two control points and the point it ends at. */
    val curves: List<List<Pt>> = listOf(
        listOf(Pt(76f, 150f), Pt(66f, 96f), Pt(112f, 100f)),
        listOf(Pt(158f, 104f), Pt(150f, 128f), Pt(166f, 88f))
    )

    val end: Pt get() = curves.last().last()

    /** The logo at the end of the route, and how far its wedges reach. */
    val logoCentre = Pt(196f, 66f)
    const val LOGO_RADIUS = 35f

    /** Where the goal pill under the logo is centred. */
    val pillCentre = Pt(196f, 128f)

    /** The ring that marks where the walk starts, and the dots of the dotted route. */
    const val START_RING_RADIUS = 9f
    const val DOT_RADIUS = 7f
    const val DASH_ON = 2f
    const val DASH_OFF = 8f

    /** One turn of the dotted route's march toward the logo. */
    const val MARCH_MILLIS = 1_400f

    /** The comet behind the dot: [TAIL_DOTS] fading dots, each [TAIL_GAP] of the route farther back. */
    const val TAIL_DOTS = 7
    const val TAIL_GAP = 0.016f

    fun tailProgress(progress: Float, index: Int): Float = max(0f, progress - (index + 1) * TAIL_GAP)
    fun tailRadius(index: Int): Float = 6f - index * 0.7f
    fun tailAlpha(index: Int): Float = 0.5f * (1f - index / TAIL_DOTS.toFloat())

    /**
     * The logo blooms as the splash screen does, but scrubbed by the walk: nothing at the start of the
     * route and the finished logo at its end.
     */
    fun bloomMillis(progress: Float): Float = progress.coerceIn(0f, 1f) * BloomMotion.DURATION_MILLIS

    /** The glow behind the logo starts at this share of the walk and is full at the end. */
    private const val HALO_FROM = 0.55f
    const val HALO_ALPHA = 0.5f
    fun haloAlpha(progress: Float): Float = ((progress - HALO_FROM) / (1f - HALO_FROM)).coerceIn(0f, 1f) * HALO_ALPHA

    /** The finished flower breathes a little and drifts round, like the logo elsewhere in the app. */
    private const val BREATH_MILLIS = 6_400f
    private const val BREATH_AMOUNT = 0.04f
    fun breath(millis: Float): Float = 1f + BREATH_AMOUNT * sin(2f * PI.toFloat() * millis / BREATH_MILLIS)
}

/**
 * The little effects the route plays: a ripple and a few petal specks off the dot at every step, and a
 * bigger burst round the logo when the goal is reached. Pure timing, [fraction] being how far (0 to 1)
 * an effect has played.
 */
object StepsRouteFx {
    const val STEP_RING_MILLIS = 650L
    const val STEP_SPECK_MILLIS = 700L
    const val STEP_SPECKS = 5
    const val BURST_RING_MILLIS = 900L
    const val BURST_SPECK_MILLIS = 1_400L
    const val BURST_SPECKS = 14

    /** Fast at first, slowing down. */
    fun easeOut(fraction: Float): Float = 1f - (1f - fraction.coerceIn(0f, 1f)).pow(3)

    fun ringRadius(from: Float, to: Float, fraction: Float): Float = from + (to - from) * easeOut(fraction)
    fun ringAlpha(fraction: Float): Float = 0.8f * (1f - fraction.coerceIn(0f, 1f))
    fun speckAlpha(fraction: Float): Float = 0.9f * (1f - fraction.coerceIn(0f, 1f))
    fun speckDistance(reach: Float, fraction: Float): Float = reach * easeOut(fraction)
}

/**
 * A few faint motes that drift up the screen behind the route, so a screen waiting for the first step
 * still looks alive. Mote [index] of [COUNT] has its own column, speed and head start.
 */
object MoteMotion {
    const val COUNT = 8
    private const val HEAD_START_MILLIS = 1_150L

    fun column(index: Int): Float = 0.08f + 0.12f * index
    private fun periodMillis(index: Int): Long = (8L + index % 4) * 1_000L

    /** How far up its journey the mote is, 0 (bottom) to 1 (top), after [millis] of motion. */
    fun journey(index: Int, millis: Long): Float {
        val period = periodMillis(index)
        val into = (millis + index * HEAD_START_MILLIS) % period
        return into.toFloat() / period
    }

    /** Invisible at either end of its journey, faint in between. */
    fun alpha(journey: Float): Float = when {
        journey < 0.15f -> 0.35f * journey / 0.15f
        journey < 0.85f -> 0.35f - 0.10f * (journey - 0.15f) / 0.70f
        else -> 0.25f * (1f - journey) / 0.15f
    }.coerceIn(0f, 1f)

    /** How far a mote drifts sideways over its whole journey, in dp. */
    const val DRIFT_DP = 24f
}

/**
 * The Measure sheet's route, in a drawing 244 units wide and 150 tall. It has no end: the dot stays
 * [HEAD_X] across while the route scrolls past it, so a walk can go on as long as the walker likes.
 * Every step moves the dot [PX_PER_STEP] units along a wavy line.
 */
object EndlessRouteGeometry {
    const val WIDTH = 244f
    const val HEIGHT = 150f
    const val PX_PER_STEP = 3.4f
    const val START_X = 34f
    const val HEAD_X = 150f

    /** How much of the route behind the dot is drawn, and how far the dotted road ahead goes. */
    const val TRACE_LENGTH = 260f
    const val AHEAD_LENGTH = 170f

    /** Where flowers grow: every [FLOWER_SPACING] units from [FIRST_FLOWER_X], above and below the line in turn. */
    const val FLOWER_SPACING = 110f
    const val FIRST_FLOWER_X = 90f
    const val FLOWER_OFFSET = 38f

    fun waveY(x: Float): Float = 78f + 30f * sin(x / 42f) + 10f * sin(x / 19f + 1.3f)

    /** Where the dot is along the route (world units) after [steps] steps. */
    fun headX(steps: Float): Float = START_X + steps * PX_PER_STEP

    /** How far the world is moved left so the dot stays at [HEAD_X] (never right: at the start the dot walks out of the bed). */
    fun scroll(steps: Float): Float = minOf(0f, HEAD_X - headX(steps))

    /** Where the drawn part of the route behind the dot begins. */
    fun traceFrom(head: Float): Float = max(START_X, head - TRACE_LENGTH)

    /** The flowers to draw: those whose x lies within [from] to [to] of the world. */
    fun flowers(from: Float, to: Float): List<Pt> {
        val first = max(0, floor((from - FIRST_FLOWER_X) / FLOWER_SPACING).toInt() + 1)
        val last = floor((to - FIRST_FLOWER_X) / FLOWER_SPACING).toInt()
        return (first..last).map { i ->
            val x = FIRST_FLOWER_X + i * FLOWER_SPACING
            Pt(x, waveY(x) + if (i % 2 == 1) -FLOWER_OFFSET else FLOWER_OFFSET)
        }
    }

    /** The edges of the drawing fade out; these are where (0 left to 1 right) it is clear. */
    const val FADE_IN_UNTIL = 0.24f
    const val FADE_OUT_FROM = 0.78f

    /** The ripple that shows the sheet is waiting for the first step. */
    const val RIPPLE_MILLIS = 1_600f
    fun rippleScale(millis: Float): Float {
        val t = (millis % RIPPLE_MILLIS) / RIPPLE_MILLIS
        return 0.7f + (2.6f - 0.7f) * t
    }
    fun rippleAlpha(millis: Float): Float = 0.8f * (1f - (millis % RIPPLE_MILLIS) / RIPPLE_MILLIS)

}
