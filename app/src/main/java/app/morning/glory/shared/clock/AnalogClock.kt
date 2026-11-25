package app.morning.glory.shared.clock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Drawing units of the dial; every length below is in these units at radius 112 and scales with it. */
private const val DIAL_RADIUS = 112f

/** The colours of one analog clock; the defaults come from the theme. */
data class AnalogClockColors(
    val disc: Color,
    val majorTick: Color,
    val minorTick: Color,
    val hand: Color,
    val secondHand: Color,
    val hub: Color,
    val hubCentre: Color
)

/** Theme colours for a clock on an ordinary screen. Screens over images pass their own. */
@Composable
fun defaultAnalogClockColors(): AnalogClockColors {
    val colors = MaterialTheme.colorScheme
    return AnalogClockColors(
        disc = colors.surfaceContainer,
        majorTick = colors.onSurfaceVariant,
        minorTick = colors.outline,
        hand = colors.onSurface,
        secondHand = colors.tertiary,
        hub = colors.primary,
        hubCentre = colors.surface
    )
}

/**
 * A quiet analog clock: a tonal disc, sixty tick marks, no numerals. The hands show the phone's
 * real time. With [animate] the second hand ticks once a second with a small bounce and the time
 * is re-read every frame; without it the face is a static picture of the time it was composed at.
 * It fills a square of twice [radius]; the caller positions it and may let the screen edge cut it off.
 */
@Composable
fun AnalogClock(
    radius: Dp,
    animate: Boolean,
    modifier: Modifier = Modifier,
    colors: AnalogClockColors = defaultAnalogClockColors()
) {
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(animate) {
        if (animate) {
            while (true) {
                withFrameNanos { }
                now = LocalTime.now()
            }
        }
    }

    Canvas(modifier = modifier.size(radius * 2)) {
        val r = size.minDimension / 2f
        val u = r / DIAL_RADIUS

        drawCircle(color = colors.disc, radius = r, center = center)

        for (i in 0 until 60) {
            val major = isMajorTick(i)
            val angle = i * 6f * PI.toFloat() / 180f
            val outer = r - 3f * u
            val inner = outer - (if (major) 11f else 5f) * u
            val dx = sin(angle)
            val dy = -cos(angle)
            drawLine(
                color = if (major) colors.majorTick else colors.minorTick,
                start = Offset(center.x + inner * dx, center.y + inner * dy),
                end = Offset(center.x + outer * dx, center.y + outer * dy),
                strokeWidth = (if (major) 2.2f else 1.1f) * u,
                cap = StrokeCap.Round
            )
        }

        drawHand(hourHandAngle(now), length = 50f * u, tail = 8f * u, width = 4.4f * u, color = colors.hand)
        drawHand(minuteHandAngle(now), length = 76f * u, tail = 10f * u, width = 3.2f * u, color = colors.hand)
        val secondAngle = if (animate) secondHandAngle(now) else 6f * now.second
        drawHand(secondAngle, length = 96f * u, tail = 16f * u, width = 1.6f * u, color = colors.secondHand)

        drawCircle(color = colors.hub, radius = 5f * u, center = center)
        drawCircle(color = colors.hubCentre, radius = 1.9f * u, center = center)
    }
}

private fun DrawScope.drawHand(angle: Float, length: Float, tail: Float, width: Float, color: Color) {
    rotate(degrees = angle, pivot = center) {
        drawLine(
            color = color,
            start = Offset(center.x, center.y + tail),
            end = Offset(center.x, center.y - length),
            strokeWidth = width,
            cap = StrokeCap.Round
        )
    }
}
