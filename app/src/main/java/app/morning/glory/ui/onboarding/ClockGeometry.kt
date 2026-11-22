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

private const val FULL_RADIUS = 112f
private const val RIGHT_INSET = 28f
private const val CENTER_Y = 84f
private const val MAX_HEIGHT_SHARE = 0.26f

/** A dial about half cut off by the right edge, shrunk on short screens so it stays in the top half. */
fun clockPlacement(width: Float, height: Float): ClockPlacement {
    val radius = min(FULL_RADIUS, height * MAX_HEIGHT_SHARE)
    val scale = radius / FULL_RADIUS
    return ClockPlacement(radius, width - RIGHT_INSET * scale, CENTER_Y * scale)
}
