package app.morning.glory.ui.alarm

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Spacing rules of the alarm screen. */
object AlarmLayoutDefaults {
    /** Free height is shared above the logo, between clock and buttons, and below the buttons. */
    const val TOP_WEIGHT = 1f
    const val MIDDLE_WEIGHT = 0.5f
    const val BOTTOM_WEIGHT = 0.3f

    /** The clock never shrinks below this share of its natural size, even if that overflows. */
    const val MIN_CLOCK_SCALE = 0.4f
}

/**
 * Where each part of the alarm screen goes, in pixels from the top of the screen area.
 * [clockTop] is the top of the clock as drawn, after it has been scaled by [clockScale].
 */
data class AlarmLayoutPlan(
    val clockScale: Float,
    val indicatorTop: Int,
    val clockTop: Int,
    val controlsTop: Int
)

/**
 * Lays out the logo, the clock and the stop/snooze controls. The logo and the controls keep their
 * size; the clock shrinks, if it has to, to fit what they leave, so the buttons are never pushed
 * off the screen. Any space left over is shared by the three weights in [AlarmLayoutDefaults].
 */
fun planAlarmLayout(
    totalHeight: Int,
    indicatorHeight: Int,
    clockHeight: Int,
    controlsHeight: Int,
    indicatorGap: Int,
    clockGap: Int
): AlarmLayoutPlan {
    val fixed = indicatorHeight + indicatorGap + clockGap + controlsHeight
    val roomForClock = (totalHeight - fixed).coerceAtLeast(0)
    val scale = if (clockHeight <= 0) {
        1f
    } else {
        (roomForClock.toFloat() / clockHeight).coerceIn(AlarmLayoutDefaults.MIN_CLOCK_SCALE, 1f)
    }
    val clockShown = clockHeight * scale
    val free = (totalHeight - fixed - clockShown).coerceAtLeast(0f)
    val weights = AlarmLayoutDefaults.TOP_WEIGHT + AlarmLayoutDefaults.MIDDLE_WEIGHT + AlarmLayoutDefaults.BOTTOM_WEIGHT

    val indicatorTop = free * AlarmLayoutDefaults.TOP_WEIGHT / weights
    val clockTop = indicatorTop + indicatorHeight + indicatorGap
    val controlsTop = clockTop + clockShown + clockGap + free * AlarmLayoutDefaults.MIDDLE_WEIGHT / weights
    return AlarmLayoutPlan(
        clockScale = scale,
        indicatorTop = indicatorTop.roundToInt(),
        clockTop = clockTop.roundToInt(),
        controlsTop = controlsTop.roundToInt()
    )
}

private const val INDICATOR = "indicator"
private const val CLOCK = "clock"
private const val CONTROLS = "controls"

/** The alarm screen's three parts, placed by [planAlarmLayout]. */
@Composable
fun AlarmScreenLayout(
    modifier: Modifier = Modifier,
    indicator: @Composable () -> Unit,
    clock: @Composable () -> Unit,
    controls: @Composable () -> Unit
) {
    Layout(
        content = {
            Box(Modifier.layoutId(INDICATOR)) { indicator() }
            Box(Modifier.layoutId(CLOCK)) { clock() }
            Box(Modifier.layoutId(CONTROLS)) { controls() }
        },
        modifier = modifier
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val loose = Constraints(maxWidth = width)

        val indicatorPlaceable = measurables.first { it.layoutId == INDICATOR }.measure(loose)
        val controlsPlaceable = measurables.first { it.layoutId == CONTROLS }.measure(loose)
        // The clock is measured at its natural height, then scaled to fit.
        val clockPlaceable = measurables.first { it.layoutId == CLOCK }.measure(loose)

        val plan = planAlarmLayout(
            totalHeight = height,
            indicatorHeight = indicatorPlaceable.height,
            clockHeight = clockPlaceable.height,
            controlsHeight = controlsPlaceable.height,
            indicatorGap = 32.dp.roundToPx(),
            clockGap = 16.dp.roundToPx()
        )

        layout(width, height) {
            indicatorPlaceable.place((width - indicatorPlaceable.width) / 2, plan.indicatorTop)
            // The layer scales around the clock's centre, so the unscaled box is moved to keep its
            // scaled top edge where the plan says.
            val shrink = clockPlaceable.height * (1f - plan.clockScale) / 2f
            clockPlaceable.placeWithLayer(
                x = (width - clockPlaceable.width) / 2,
                y = (plan.clockTop - shrink).roundToInt()
            ) {
                scaleX = plan.clockScale
                scaleY = plan.clockScale
            }
            controlsPlaceable.place((width - controlsPlaceable.width) / 2, plan.controlsTop)
        }
    }
}
