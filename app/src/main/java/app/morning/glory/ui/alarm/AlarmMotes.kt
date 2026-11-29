package app.morning.glory.ui.alarm

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

/** How high up the screen a mote gets, as a share of its height. */
private const val RISE = 0.55f
private const val MOTE_RADIUS_DP = 2.5f

/**
 * A few faint dots drifting up the screen behind the Steps route, so the screen looks alive even before
 * the first step. Drawn in `onSurface`; the clock is read while drawing, so nothing recomposes.
 */
@Composable
fun AlarmMotes(modifier: Modifier = Modifier) {
    val colour = MaterialTheme.colorScheme.onSurface
    val clock = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) withFrameNanos { clock.longValue = it }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val millis = clock.longValue / 1_000_000L
        val radius = MOTE_RADIUS_DP.dp.toPx()
        for (i in 0 until MoteMotion.COUNT) {
            val journey = MoteMotion.journey(i, millis)
            val alpha = MoteMotion.alpha(journey)
            if (alpha <= 0f) continue
            drawCircle(
                color = colour.copy(alpha = alpha),
                radius = radius,
                center = Offset(
                    x = size.width * MoteMotion.column(i) + MoteMotion.DRIFT_DP.dp.toPx() * journey,
                    y = size.height - size.height * RISE * journey
                )
            )
        }
    }
}
