package app.morning.glory.ui.onboarding

import kotlin.math.min

/** All values are in the unit of the screen size they were computed from (dp). */
data class LogoPlacement(val radius: Float, val centerX: Float, val centerY: Float)

private const val WIDTH_SHARE = 0.52f
private const val MAX_HEIGHT_SHARE = 0.25f
private const val RIGHT_INSET_OF_RADIUS = 0.25f
private const val CENTER_Y_SHARE = 0.30f

/**
 * A big logo sitting in the free space above the welcome text, about a third cut off by the right
 * edge. Its radius follows the screen width and is capped by the height so it stays above the text.
 */
fun logoPlacement(width: Float, height: Float): LogoPlacement {
    val radius = min(width * WIDTH_SHARE, height * MAX_HEIGHT_SHARE)
    return LogoPlacement(radius, width - RIGHT_INSET_OF_RADIUS * radius, height * CENTER_Y_SHARE)
}
