package app.morning.glory.ui.alarm

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** How far the thumb has travelled, 0 (resting) to 1 (far end). Zero when the track leaves no room to slide. */
fun slideProgress(offsetPx: Float, trackPx: Float, thumbPx: Float): Float {
    val travel = trackPx - thumbPx
    if (travel <= 0f) return 0f
    return (offsetPx / travel).coerceIn(0f, 1f)
}

private const val COMPLETE_AT = 0.85f

/** A slide counts once it is nearly all the way across; a tap or a short drag never does. */
fun isSlideComplete(progress: Float): Boolean = progress >= COMPLETE_AT

private val TrackHeight = 64.dp
private val ThumbSize = 56.dp
private val ThumbMargin = 4.dp

/**
 * A pill-shaped track with a thumb to drag to the far end. [onComplete] runs once per slide; the
 * thumb then springs back, so a flow that returns to this screen (the QR scanner) can be tried
 * again. While [animate] is on the label softly pulses to say "drag me".
 */
@Composable
fun SlideToStop(
    label: String,
    animate: Boolean,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var dragPx by remember { mutableFloatStateOf(0f) }
    var busy by remember { mutableStateOf(false) }

    val pulse = if (animate) {
        rememberInfiniteTransition(label = "slide hint").animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1_200), RepeatMode.Reverse),
            label = "slide hint alpha"
        ).value
    } else {
        1f
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth(0.85f)
            .widthIn(min = 200.dp, max = 360.dp)
            .height(TrackHeight)
            .clip(CircleShape)
            .background(colors.onSurface.copy(alpha = 0.14f))
            .border(1.dp, colors.onSurface.copy(alpha = 0.22f), CircleShape)
    ) {
        val margin = with(density) { ThumbMargin.toPx() }
        val thumb = with(density) { ThumbSize.toPx() }
        val trackPx = with(density) { maxWidth.toPx() } - 2 * margin
        val travel = (trackPx - thumb).coerceAtLeast(0f)
        val progress = slideProgress(dragPx, trackPx, thumb)

        Text(
            text = label,
            fontSize = 18.sp,
            color = colors.onSurface,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = ThumbSize)
                .graphicsLayer { alpha = pulse * (1f - progress) }
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = ThumbMargin)
                .offset { IntOffset(dragPx.roundToInt(), 0) }
                .size(ThumbSize)
                .clip(CircleShape)
                .background(colors.primary)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        if (!busy) dragPx = (dragPx + delta).coerceIn(0f, travel)
                    },
                    onDragStopped = {
                        val done = isSlideComplete(slideProgress(dragPx, trackPx, thumb))
                        scope.launch {
                            if (done && !busy) {
                                busy = true
                                dragPx = travel
                                onComplete()
                                animate(travel, 0f, animationSpec = spring()) { value, _ -> dragPx = value }
                                busy = false
                            } else if (!busy) {
                                animate(dragPx, 0f, animationSpec = spring()) { value, _ -> dragPx = value }
                            }
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardDoubleArrowRight,
                contentDescription = label,
                tint = colors.onPrimary
            )
        }
    }
}
