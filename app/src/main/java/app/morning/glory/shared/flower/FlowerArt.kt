package app.morning.glory.shared.flower

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate

/** One ring of six petals of [shape] round [center], turned by [rotation] degrees; [radius] is the flower's outer radius. */
internal fun DrawScope.drawPetalRing(shape: PetalShape, center: Offset, radius: Float, rotation: Float, color: Color) {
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

/** Runs [block] into a layer that is composited with [alpha] as a whole, so overlapping shapes do not add up. */
internal inline fun DrawScope.withLayerAlpha(alpha: Float, block: () -> Unit) {
    val paint = Paint().apply { this.alpha = alpha }
    val canvas = drawContext.canvas
    canvas.saveLayer(Rect(Offset.Zero, size), paint)
    block()
    canvas.restore()
}
