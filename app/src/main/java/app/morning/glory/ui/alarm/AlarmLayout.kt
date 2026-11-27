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
 * [middleTop] is where the optional middle part (the step trail, a note) starts, centred between
 * the clock and the controls; it is meaningless when there is no middle part.
 */
data class AlarmLayoutPlan(
    val clockScale: Float,
    val indicatorTop: Int,
    val clockTop: Int,
    val controlsTop: Int,
    val middleTop: Int
)

/**
 * Lays out the logo, the clock and the stop/snooze controls, and between the last two an optional
 * middle part of [middleHeight] with at least [middleGap] above and below it. The logo, the middle
 * part and the controls keep their size; the clock shrinks, if it has to, to fit what they leave,
 * so the buttons are never pushed off the screen. Any space left over is shared by the three
 * weights in [AlarmLayoutDefaults].
 */
fun planAlarmLayout(
    totalHeight: Int,
    indicatorHeight: Int,
    clockHeight: Int,
    controlsHeight: Int,
    indicatorGap: Int,
    clockGap: Int,
    middleHeight: Int = 0,
    middleGap: Int = 0
): AlarmLayoutPlan {
    val middleBlock = if (middleHeight > 0) middleHeight + 2 * middleGap else 0
    val fixed = indicatorHeight + indicatorGap + clockGap + controlsHeight + middleBlock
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
    val between = free * AlarmLayoutDefaults.MIDDLE_WEIGHT / weights
    val belowClock = clockTop + clockShown + clockGap
    val controlsTop = belowClock + middleBlock + between
    val middleTop = belowClock + middleGap + between / 2
    return AlarmLayoutPlan(
        clockScale = scale,
        indicatorTop = indicatorTop.roundToInt(),
        clockTop = clockTop.roundToInt(),
        controlsTop = controlsTop.roundToInt(),
        middleTop = middleTop.roundToInt()
    )
}

private const val INDICATOR = "indicator"
private const val CLOCK = "clock"
private const val CONTROLS = "controls"
private const val MIDDLE = "middle"

/** The alarm screen's parts, placed by [planAlarmLayout]; [middle] sits between the clock and the controls. */
@Composable
fun AlarmScreenLayout(
    modifier: Modifier = Modifier,
    indicator: @Composable () -> Unit,
    clock: @Composable () -> Unit,
    controls: @Composable () -> Unit,
    middle: (@Composable () -> Unit)? = null
) {
    Layout(
        content = {
            Box(Modifier.layoutId(INDICATOR)) { indicator() }
            Box(Modifier.layoutId(CLOCK)) { clock() }
            Box(Modifier.layoutId(CONTROLS)) { controls() }
            if (middle != null) Box(Modifier.layoutId(MIDDLE)) { middle() }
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
        val middlePlaceable = measurables.firstOrNull { it.layoutId == MIDDLE }?.measure(loose)

        val plan = planAlarmLayout(
            totalHeight = height,
            indicatorHeight = indicatorPlaceable.height,
            clockHeight = clockPlaceable.height,
            controlsHeight = controlsPlaceable.height,
            indicatorGap = 32.dp.roundToPx(),
            clockGap = 16.dp.roundToPx(),
            middleHeight = middlePlaceable?.height ?: 0,
            middleGap = 24.dp.roundToPx()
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
            middlePlaceable?.place((width - middlePlaceable.width) / 2, plan.middleTop)
            controlsPlaceable.place((width - controlsPlaceable.width) / 2, plan.controlsTop)
        }
    }
}
