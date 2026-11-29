package app.morning.glory.ui.alarm

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private const val STEP_SLIDE_MILLIS = 380
private const val ROUTE_SAMPLE = 4f

/**
 * The Measure sheet's picture: a glowing dot walks a wavy route that never ends, so the walker can go as
 * far as they like. The route scrolls past the dot, flowers grow beside it, and its edges fade away. No
 * count is shown; the dot only moves with every step. Before the first step the dot pulses at the bed.
 * Without [animate] it jumps instead of sliding and does not pulse.
 */
@Composable
fun EndlessRoute(steps: Int, animate: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    val walked = remember { Animatable(steps.toFloat()) }
    LaunchedEffect(steps, animate) {
        if (animate) walked.animateTo(steps.toFloat(), tween(STEP_SLIDE_MILLIS, easing = FastOutSlowInEasing)) else walked.snapTo(steps.toFloat())
    }

    // Only runs while the dot waits at the bed; read in the draw block, so the sheet is not recomposed for it.
    val clock = remember { mutableLongStateOf(0L) }
    val waiting = steps <= 0
    LaunchedEffect(animate, waiting) {
        if (!animate || !waiting) return@LaunchedEffect
        while (true) withFrameNanos { clock.longValue = it }
    }

    // Only the opacity of the fade matters (it is painted with DstIn), so any opaque theme colour will do.
    val opaque = colors.surface
    val fade = remember(opaque) {
        Brush.horizontalGradient(
            0f to Color.Transparent,
            EndlessRouteGeometry.FADE_IN_UNTIL to opaque,
            EndlessRouteGeometry.FADE_OUT_FROM to opaque,
            1f to Color.Transparent
        )
    }
    val trace = remember { Path() }
    val ahead = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(EndlessRouteGeometry.WIDTH / EndlessRouteGeometry.HEIGHT)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            // The fade is painted over the drawing, so the drawing is made in a layer of its own.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val unit = size.width / EndlessRouteGeometry.WIDTH
        val steppedTo = walked.value
        val head = EndlessRouteGeometry.headX(steppedTo)
        val scroll = EndlessRouteGeometry.scroll(steppedTo)
        val headAt = Offset(head, EndlessRouteGeometry.waveY(head))

        withTransform({
            scale(unit, unit, Offset.Zero)
            translate(left = scroll, top = 0f)
        }) {
            wave(ahead, head, head + EndlessRouteGeometry.AHEAD_LENGTH)
            drawPath(
                path = ahead,
                color = colors.outline,
                style = Stroke(width = 3f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 8f)))
            )
            wave(trace, EndlessRouteGeometry.traceFrom(head), head)
            drawPath(trace, colors.primary, style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))

            for (flower in EndlessRouteGeometry.flowers(from = -scroll - 20f, to = -scroll + EndlessRouteGeometry.WIDTH + 20f)) {
                drawFlower(Offset(flower.x, flower.y), petal = colors.tertiary.copy(alpha = 0.75f), centre = colors.primary)
            }
            drawBed(colors.secondaryContainer, colors.outline, colors.primary)

            if (animate && waiting) {
                val millis = clock.longValue / 1_000_000f
                drawCircle(
                    color = colors.primary.copy(alpha = EndlessRouteGeometry.rippleAlpha(millis)),
                    radius = StepsRouteGeometry.DOT_RADIUS * EndlessRouteGeometry.rippleScale(millis),
                    center = headAt,
                    style = Stroke(width = 2f)
                )
            }
            drawCircle(colors.primary.copy(alpha = 0.25f), StepsRouteGeometry.DOT_RADIUS + 5f, headAt)
            drawCircle(colors.primary.copy(alpha = 0.45f), StepsRouteGeometry.DOT_RADIUS + 2.5f, headAt)
            drawCircle(colors.primary, StepsRouteGeometry.DOT_RADIUS, headAt)
        }

        drawRect(brush = fade, blendMode = BlendMode.DstIn)
    }
}

/** Fills [into] with the wavy line between world x [from] and [to]. */
private fun wave(into: Path, from: Float, to: Float) {
    into.reset()
    into.moveTo(from, EndlessRouteGeometry.waveY(from))
    var x = from + ROUTE_SAMPLE
    while (x < to) {
        into.lineTo(x, EndlessRouteGeometry.waveY(x))
        x += ROUTE_SAMPLE
    }
    into.lineTo(to, EndlessRouteGeometry.waveY(to))
}

/** A small Morning Glory: six petals round a heart. */
private fun DrawScope.drawFlower(at: Offset, petal: Color, centre: Color) {
    val scale = 0.55f
    for (k in 0 until 6) {
        rotate(degrees = k * 60f, pivot = at) {
            drawOval(
                color = petal,
                topLeft = Offset(at.x - 5f * scale, at.y - (9f + 8f) * scale),
                size = Size(10f * scale, 16f * scale)
            )
        }
    }
    drawCircle(centre, 3.2f * scale, at)
}

/** The bed the walk starts from, in world units, beside where the route begins. */
private fun DrawScope.drawBed(blanket: Color, frame: Color, pillow: Color) {
    val top = EndlessRouteGeometry.waveY(EndlessRouteGeometry.START_X) - 2f
    val left = 8f
    drawRoundRect(blanket, Offset(left, top + 10f), Size(26f, 10f), CornerRadius(3f))
    drawRoundRect(frame, Offset(left, top), Size(4f, 20f), CornerRadius(1.5f))
    drawOval(pillow.copy(alpha = 0.85f), Offset(left + 3f, top + 5f), Size(12f, 6f))
}
