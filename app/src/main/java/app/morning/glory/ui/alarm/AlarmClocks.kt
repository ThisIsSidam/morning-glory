package app.morning.glory.ui.alarm

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.morning.glory.core.alarmscreen.ClockStyle
import app.morning.glory.shared.clock.AnalogClock
import app.morning.glory.shared.clock.AnalogClockColors
import java.time.LocalTime
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** The current time, refreshed just after every second so the clock keeps moving while the alarm rings. */
@Composable
fun rememberNow(): State<LocalTime> {
    val now = remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val current = LocalTime.now()
            now.value = current
            delay((1_000L - current.nano / 1_000_000L).coerceAtLeast(50L))
        }
    }
    return now
}

/**
 * The time in one of the three styles, at its natural size ([AlarmScreenLayout] shrinks it to fit
 * short screens); [animate] lets the analog second hand tick. Text uses `onSurface`, the accent `primary`.
 */
@Composable
fun AlarmClock(
    style: ClockStyle,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val time by rememberNow()
    val colors = MaterialTheme.colorScheme

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        when (style) {
            ClockStyle.DIGITAL -> {
                Text(
                    text = digitalText(time),
                    fontSize = 120.sp,
                    color = colors.onSurface,
                    letterSpacing = (-2).sp
                )
            }

            ClockStyle.STACKED -> {
                val (hours, minutes) = stackedParts(time)
                StackedDigits(hours, colors.onSurface)
                StackedDigits(minutes, colors.primary)
            }

            ClockStyle.ANALOG -> {
                AnalogClock(
                    radius = 124.dp,
                    animate = animate,
                    colors = alarmDialColors()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = digitalText(time),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface
                )
            }
        }
    }
}

private const val STACKED_FONT_SIZE = 200f

/**
 * One row of the stacked clock. The row is only as tall as the digits (see [digitRowHeight]) and the
 * text is placed by its baseline, so the font's own line spacing never pushes the two rows apart.
 */
@Composable
private fun StackedDigits(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        fontSize = STACKED_FONT_SIZE.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-6).sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
            val fontPx = STACKED_FONT_SIZE.sp.toPx()
            val digits = (fontPx * DIGIT_HEIGHT_EM).roundToInt()
            val rowHeight = digitRowHeight(fontPx).roundToInt()
            // Digits sit on the baseline; centre that band of digits in the row.
            val baselineY = (rowHeight - digits) / 2 + digits
            layout(placeable.width, rowHeight) {
                placeable.place(0, baselineY - placeable[LastBaseline])
            }
        }
    )
}

/** Dial colours for a clock over a background that may be a photo: a dim disc, light ticks and hands. */
@Composable
private fun alarmDialColors(): AnalogClockColors {
    val colors = MaterialTheme.colorScheme
    return AnalogClockColors(
        disc = colors.scrim.copy(alpha = 0.28f),
        majorTick = colors.onSurface,
        minorTick = colors.onSurface.copy(alpha = 0.45f),
        hand = colors.onSurface,
        secondHand = colors.primary,
        hub = colors.primary,
        hubCentre = colors.surface
    )
}
