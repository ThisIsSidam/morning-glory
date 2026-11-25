package app.morning.glory.ui.onboarding

import kotlin.math.min

/** All values are in the unit of the screen size they were computed from (dp). */
data class FlowerPlacement(val radius: Float, val centerX: Float, val centerY: Float)

private const val WIDTH_SHARE = 0.52f
private const val MAX_HEIGHT_SHARE = 0.25f
private const val RIGHT_INSET_OF_RADIUS = 0.25f
private const val CENTER_Y_SHARE = 0.30f

/**
 * A big flower sitting in the free space above the welcome text, about a third cut off by the right
 * edge. Its radius follows the screen width, so its left edge stays right of the logo in the top
 * left corner (at 0.35 of the width), and is capped by the height so it stays above the text.
 */
fun flowerPlacement(width: Float, height: Float): FlowerPlacement {
    val radius = min(width * WIDTH_SHARE, height * MAX_HEIGHT_SHARE)
    return FlowerPlacement(radius, width - RIGHT_INSET_OF_RADIUS * radius, height * CENTER_Y_SHARE)
}
