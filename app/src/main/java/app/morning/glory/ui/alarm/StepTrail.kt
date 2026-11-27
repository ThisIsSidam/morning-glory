package app.morning.glory.ui.alarm

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** What the trail is showing. */
enum class TrailState {
    /** No steps yet: the trail stands still and breathes softly, asking for the first step. */
    WAITING,

    /** Walking: each step slides the trail down by one print. */
    WALKING,

    /** The goal is reached: the trail stops, in the accent colour. */
    DONE;

    companion object {
        fun of(steps: Int, done: Boolean): TrailState = when {
            done -> DONE
            steps <= 0 -> WAITING
            else -> WALKING
        }
    }
}

/** The drawing's 96 x 184 units at 1.46 dp each, a trail about as tall as a third of the screen. */
private val TrailWidth = 140.dp
private val TrailHeight = 268.dp

private const val STEP_SLIDE_MILLIS = 380
private const val BREATHE_MILLIS = 1_200
private const val BREATHE_LOW = 0.18f
private const val BREATHE_HIGH = 0.55f
private const val STILL_ALPHA = 0.4f

/**
 * A column of footprints that slides down by one print for each of [steps], fading in at the top
 * and out above the clear ground where [StepTrailWithCount] puts the count, with a faint tail below it.
 * Without [animate] (the system turned animations off) the trail jumps instead of sliding and does
 * not breathe.
 */
@Composable
fun StepTrail(
    steps: Int,
    state: TrailState,
    color: Color,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val phase = remember { Animatable(steps.toFloat()) }
    LaunchedEffect(steps, animate) {
        if (animate) {
            phase.animateTo(steps.toFloat(), tween(STEP_SLIDE_MILLIS, easing = FastOutSlowInEasing))
        } else {
            phase.snapTo(steps.toFloat())
        }
    }

    // The breathing only runs while it is shown, so a walking or finished trail wakes no frames for it.
    val breathing = if (state == TrailState.WAITING && animate) {
        rememberInfiniteTransition(label = "trail breathing").animateFloat(
            initialValue = BREATHE_LOW,
            targetValue = BREATHE_HIGH,
            animationSpec = infiniteRepeatable(tween(BREATHE_MILLIS, easing = LinearEasing), RepeatMode.Reverse),
            label = "trail breathing alpha"
        )
    } else {
        null
    }

    val fade = remember(color) {
        Brush.verticalGradient(
            colorStops = StepTrailGeometry.fadeStops
                .map { (offset, opacity) -> offset to color.copy(alpha = opacity) }
                .toTypedArray()
        )
    }

    Canvas(
        modifier = modifier
            .size(TrailWidth, TrailHeight)
            .graphicsLayer {
                // The fade is painted over the prints, so they are drawn in a layer of their own.
                compositingStrategy = CompositingStrategy.Offscreen
                alpha = if (state == TrailState.WAITING) breathing?.value ?: STILL_ALPHA else 1f
            }
    ) {
        val unit = size.width / StepTrailGeometry.WIDTH
        for (print in StepTrailGeometry.prints(phase.value)) {
            withTransform({
                translate(print.x * unit, print.y * unit)
                rotate(print.rotationDegrees, Offset.Zero)
            }) {
                drawOval(
                    color = color,
                    topLeft = Offset(-StepTrailGeometry.SOLE_RX * unit, (StepTrailGeometry.SOLE_CY - StepTrailGeometry.SOLE_RY) * unit),
                    size = Size(2 * StepTrailGeometry.SOLE_RX * unit, 2 * StepTrailGeometry.SOLE_RY * unit)
                )
                drawOval(
                    color = color,
                    topLeft = Offset(-StepTrailGeometry.HEEL_RX * unit, (StepTrailGeometry.HEEL_CY - StepTrailGeometry.HEEL_RY) * unit),
                    size = Size(2 * StepTrailGeometry.HEEL_RX * unit, 2 * StepTrailGeometry.HEEL_RY * unit)
                )
            }
        }
        drawRect(brush = fade, blendMode = BlendMode.DstIn)
    }
}

/** The [StepTrail] with [count] centred, at [StepTrailGeometry.COUNT_CENTRE], on the clear ground its fade leaves. */
@Composable
fun StepTrailWithCount(
    steps: Int,
    state: TrailState,
    color: Color,
    animate: Boolean,
    modifier: Modifier = Modifier,
    count: @Composable () -> Unit
) {
    Box(modifier = modifier.size(TrailWidth, TrailHeight)) {
        StepTrail(steps = steps, state = state, color = color, animate = animate)
        // A band as tall as twice the distance from the count's centre to the bottom, sitting on the
        // bottom edge, has that centre as its own: the count is centred in it.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(TrailHeight * (2f * (1f - StepTrailGeometry.COUNT_CENTRE))),
            contentAlignment = Alignment.Center
        ) {
            // The text may be wider than the trail ("Good morning"), so it is not limited to its width.
            Box(modifier = Modifier.wrapContentSize(unbounded = true), contentAlignment = Alignment.Center) {
                count()
            }
        }
    }
}
