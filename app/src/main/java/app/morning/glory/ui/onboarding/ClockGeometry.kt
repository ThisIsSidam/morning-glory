package app.morning.glory.ui.onboarding

import java.time.LocalTime
import kotlin.math.min

/** Degrees clockwise from 12 o'clock; the hour hand creeps with the minutes and seconds. */
fun hourHandAngle(time: LocalTime): Float =
    (time.hour % 12) * 30f + time.minute * 0.5f + time.second / 120f

fun minuteHandAngle(time: LocalTime): Float =
    time.minute * 6f + time.second * 0.1f

/** The second hand's angle including the tick bounce, so it can be slightly behind (negative) just after a minute starts. */
fun secondHandAngle(time: LocalTime): Float =
    6f * time.second + tickBounce(time.nano / 1_000_000_000f)

private const val STEP_DEGREES = 6f
private const val OVERSHOOT_DEGREES = 1.8f
private const val OVERSHOOT_AT = 0.12f
private const val SETTLED_AT = 0.30f

/**
 * Where the second hand is, in degrees, relative to the resting position of the current second.
 * It starts one step behind, shoots past the mark by [OVERSHOOT_DEGREES] and settles on it, then
 * holds still for the rest of the second.
 */
fun tickBounce(fraction: Float): Float {
    val f = fraction.coerceIn(0f, 1f)
    return when {
        f < OVERSHOOT_AT -> {
            val t = f / OVERSHOOT_AT
            val eased = 1f - (1f - t) * (1f - t) * (1f - t)
            -STEP_DEGREES + (OVERSHOOT_DEGREES + STEP_DEGREES) * eased
        }
        f < SETTLED_AT -> {
            val t = (f - OVERSHOOT_AT) / (SETTLED_AT - OVERSHOOT_AT)
            OVERSHOOT_DEGREES * (1f - t * t * (3f - 2f * t))
        }
        else -> 0f
    }
}

fun isMajorTick(index: Int): Boolean = index % 5 == 0

/** All values are in the unit of the screen size they were computed from (dp). */
data class ClockPlacement(val radius: Float, val centerX: Float, val centerY: Float)

private const val WIDTH_SHARE = 0.52f
private const val MAX_HEIGHT_SHARE = 0.25f
private const val RIGHT_INSET_OF_RADIUS = 0.25f
private const val CENTER_Y_SHARE = 0.30f

/**
 * A big dial sitting in the free space above the welcome text, about a third cut off by the right
 * edge. Its radius follows the screen width, so its left edge stays right of the logo in the top
 * left corner (at 0.35 of the width), and is capped by the height so it stays above the text.
 */
fun clockPlacement(width: Float, height: Float): ClockPlacement {
    val radius = min(width * WIDTH_SHARE, height * MAX_HEIGHT_SHARE)
    return ClockPlacement(radius, width - RIGHT_INSET_OF_RADIUS * radius, height * CENTER_Y_SHARE)
}
