package app.morning.glory.shared.logo

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import app.morning.glory.shared.flower.FlowerGeometry
import app.morning.glory.shared.flower.drawPetalRing
import app.morning.glory.shared.flower.withLayerAlpha
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The logo as a composable: [wedge] for the six wedges and [heart] for the flower's inner ring
 * showing inside them. The caller passes theme colours, normally a role and the role drawn on it.
 * It fills the smaller side of the space it is given.
 */
@Composable
fun MorningGloryLogo(wedge: Color, heart: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawLogo(center = center, radius = min(size.width, size.height) / 2f, wedge = wedge, heart = heart)
    }
}

/**
 * Draws the logo centred on [center], its wedges reaching [radius] pixels out. [rotationDegrees]
 * turns the wedges and [heartRotationDegrees] the heart, so the two can drift against each other
 * (the heart is clipped to the wedges, so it never shows in the gaps). The heart is drawn as one
 * translucent layer, so its overlapping petals do not get darker.
 */
fun DrawScope.drawLogo(
    center: Offset,
    radius: Float,
    wedge: Color,
    heart: Color,
    rotationDegrees: Float = 0f,
    heartRotationDegrees: Float = 0f
) {
    val wedges = logoPath(center, radius, rotationDegrees)
    drawPath(wedges, wedge)
    clipPath(wedges) {
        withLayerAlpha(LogoGeometry.HEART_ALPHA) {
            drawPetalRing(
                shape = FlowerGeometry.inner,
                center = center,
                radius = radius * LogoGeometry.HEART_RADIUS,
                rotation = heartRotationDegrees,
                color = heart
            )
        }
    }
}

/** The wedges alone in one [color], with no heart: a stamp that is cheap to draw many times. */
fun DrawScope.drawLogoSilhouette(center: Offset, radius: Float, color: Color, rotationDegrees: Float = 0f) {
    drawPath(logoPath(center, radius, rotationDegrees), color)
}

/** All six wedges as one path. */
private fun logoPath(center: Offset, radius: Float, rotationDegrees: Float): Path {
    val path = Path()
    val points = LogoGeometry.outlinePoints
    for (angle in LogoGeometry.wedgeAngles(rotationDegrees)) {
        val turn = Math.toRadians(angle.toDouble())
        val c = cos(turn).toFloat()
        val s = sin(turn).toFloat()
        for (i in 0 until points) {
            val x = WEDGE_OUTLINE[2 * i]
            val y = WEDGE_OUTLINE[2 * i + 1]
            // Turning clockwise on a screen whose y axis points down.
            val px = center.x + (x * c - y * s) * radius
            val py = center.y + (x * s + y * c) * radius
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
    }
    return path
}
