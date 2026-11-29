package app.morning.glory.shared.logo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import app.morning.glory.core.splash.BloomMotion
import app.morning.glory.shared.flower.FlowerGeometry
import app.morning.glory.shared.flower.drawPetalRing
import app.morning.glory.shared.flower.withLayerAlpha
import kotlin.math.cos
import kotlin.math.sin

/**
 * The logo blooming, as it is at [millis] of [BloomMotion] (0 nothing, [BloomMotion.DURATION_MILLIS] the
 * finished logo): the wedges spring out one after another, then the heart turns open. The splash screen
 * plays the motion in time; the alarm's route scrubs it with how far the walk has got.
 * [rotationDegrees] and [heartRotationDegrees] turn the wedges and the heart on top of the motion, so the
 * finished flower can keep drifting. [wedge] colours the wedges and [heart] the heart.
 */
fun DrawScope.drawBloomingLogo(
    centre: Offset,
    radius: Float,
    millis: Float,
    wedge: Color,
    heart: Color,
    rotationDegrees: Float = 0f,
    heartRotationDegrees: Float = 0f
) {
    val shown = Path()
    for (k in 0 until LogoGeometry.WEDGES) {
        val state = BloomMotion.wedge(k, millis)
        if (state.alpha <= 0f || state.scale <= 0f) continue
        val path = logoWedgePath(centre, radius * state.scale, state.degrees + rotationDegrees)
        drawPath(path, wedge, alpha = state.alpha)
        shown.addPath(path)
    }

    val heartState = BloomMotion.heart(millis)
    if (heartState.alpha > 0f) {
        clipPath(shown) {
            withLayerAlpha(LogoGeometry.HEART_ALPHA * heartState.alpha) {
                drawPetalRing(
                    shape = FlowerGeometry.inner,
                    center = centre,
                    radius = radius * heartState.scale * LogoGeometry.HEART_RADIUS,
                    rotation = heartState.degrees + heartRotationDegrees,
                    color = heart
                )
            }
        }
    }
}

/** One wedge of the logo, [radius] long, pointing [degrees] clockwise from straight up. */
fun logoWedgePath(centre: Offset, radius: Float, degrees: Float): Path {
    val turn = Math.toRadians(degrees.toDouble())
    val c = cos(turn).toFloat()
    val s = sin(turn).toFloat()
    val path = Path()
    for (i in 0 until WEDGE_OUTLINE.size / 2) {
        val x = WEDGE_OUTLINE[2 * i]
        val y = WEDGE_OUTLINE[2 * i + 1]
        // Turning clockwise on a screen whose y axis points down.
        val px = centre.x + (x * c - y * s) * radius
        val py = centre.y + (x * s + y * c) * radius
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    return path
}
