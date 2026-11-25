package app.morning.glory.shared.flower

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate

/**
 * Draws the flower centred on [center] with its outer petals reaching [radius] pixels. The caller
 * passes theme colours: [petal] for the outer petals, [glow] for the soft inner ring and [hub] for
 * the centre disc (normally the colour of whatever is behind the flower, so it reads as a hole).
 * Each ring is drawn as one translucent layer so overlapping petals do not get darker.
 */
fun DrawScope.drawFlower(
    center: Offset,
    radius: Float,
    rotationDegrees: Float,
    innerRotationDegrees: Float,
    petal: Color,
    glow: Color,
    hub: Color
) {
    withLayerAlpha(FlowerGeometry.OUTER_ALPHA) {
        drawPetalRing(FlowerGeometry.outer, center, radius, rotationDegrees, petal)
    }
    withLayerAlpha(FlowerGeometry.INNER_ALPHA) {
        drawPetalRing(FlowerGeometry.inner, center, radius, innerRotationDegrees, glow)
    }
    drawCircle(color = hub, radius = radius * FlowerGeometry.HUB_RADIUS, center = center)
}

/**
 * A cheaper flower for drawing many at once (the blooms pattern): the outer petals in one opaque
 * [color], no translucent layers, a [hub] disc in the middle.
 */
fun DrawScope.drawFlatFlower(center: Offset, radius: Float, rotationDegrees: Float, color: Color, hub: Color) {
    drawPetalRing(FlowerGeometry.outer, center, radius, rotationDegrees, color)
    drawCircle(color = hub, radius = radius * FlowerGeometry.HUB_RADIUS, center = center)
}

/**
 * The outer petals of the flat flower as a stamp for an off-screen bitmap: petals in [color] with the
 * hub cut out to transparency. Drawn once into an image and then tinted and rotated per flower, which
 * is far cheaper than drawing every petal of every flower each frame.
 */
fun DrawScope.drawFlowerSilhouette(center: Offset, radius: Float, color: Color) {
    drawPetalRing(FlowerGeometry.outer, center, radius, 0f, color)
    drawCircle(color = color, radius = radius * FlowerGeometry.HUB_RADIUS, center = center, blendMode = BlendMode.Clear)
}

private fun DrawScope.drawPetalRing(shape: PetalShape, center: Offset, radius: Float, rotation: Float, color: Color) {
    val across = shape.radiusAcross * radius
    val along = shape.radiusAlong * radius
    val top = center.y - shape.tip * radius
    for (angle in FlowerGeometry.petalAngles(rotation)) {
        rotate(degrees = angle, pivot = center) {
            drawOval(
                color = color,
                topLeft = Offset(center.x - across, top),
                size = Size(across * 2f, along * 2f)
            )
        }
    }
}

private inline fun DrawScope.withLayerAlpha(alpha: Float, block: () -> Unit) {
    val paint = Paint().apply { this.alpha = alpha }
    val canvas = drawContext.canvas
    canvas.saveLayer(Rect(Offset.Zero, size), paint)
    block()
    canvas.restore()
}
