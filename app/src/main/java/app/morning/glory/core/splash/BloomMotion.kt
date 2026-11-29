package app.morning.glory.core.splash

import kotlin.math.max
import kotlin.math.pow

/**
 * The start-up animation: the logo blooming. Each of the six wedges springs out of the centre, swirling into
 * place one after another, then the flower heart turns open inside them. It ends in the logo's resting pose,
 * the same as the launcher icon. Pure numbers (times in milliseconds from the start), so the timing can be
 * tested without drawing anything.
 */
object BloomMotion {
    const val DURATION_MILLIS = 1450

    private const val WEDGE_START = 100f
    private const val WEDGE_STAGGER = 85f
    private const val WEDGE_MILLIS = 560f
    private const val HEART_START = 760f
    private const val HEART_MILLIS = 650f

    /** How far a wedge is turned back, in degrees, before it swirls into place. */
    private const val WEDGE_SWIRL = 55f

    /** Where one wedge is at some moment: [degrees] clockwise from straight up, [scale] of its full size, and how [alpha] visible. */
    data class WedgeState(val degrees: Float, val scale: Float, val alpha: Float)

    /** The flower heart: how visible, how big against its resting size, and turned by [degrees]. */
    data class HeartState(val alpha: Float, val scale: Float, val degrees: Float)

    fun wedge(index: Int, millis: Float): WedgeState {
        val progress = clamp((millis - (WEDGE_START + WEDGE_STAGGER * index)) / WEDGE_MILLIS)
        return WedgeState(
            degrees = 60f * index - WEDGE_SWIRL * (1f - easeOutCubic(progress)),
            scale = max(0f, easeOutBack(progress, 1.9f)),
            alpha = clamp(progress * 5f)
        )
    }

    fun heart(millis: Float): HeartState {
        val progress = clamp((millis - HEART_START) / HEART_MILLIS)
        return HeartState(
            alpha = easeOutCubic(progress),
            scale = 0.5f + 0.5f * easeOutBack(progress, 1.6f),
            degrees = 90f * (1f - easeOutCubic(progress))
        )
    }

    internal fun clamp(v: Float): Float = v.coerceIn(0f, 1f)

    internal fun easeOutCubic(t: Float): Float = 1f - (1f - t).pow(3)

    /** Overshoots past 1 by an amount set by [s] and settles back to exactly 1 at the end. */
    internal fun easeOutBack(t: Float, s: Float): Float = 1f + (s + 1f) * (t - 1f).pow(3) + s * (t - 1f).pow(2)
}
