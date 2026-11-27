package app.morning.glory.ui.alarm

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import java.time.LocalTime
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
 * The time as big digital text, at its natural size ([AlarmScreenLayout] shrinks it to fit short
 * screens). The text uses the theme's `onSurface`.
 */
@Composable
fun AlarmClock(modifier: Modifier = Modifier) {
    val time by rememberNow()
    Text(
        text = digitalText(time),
        fontSize = 120.sp,
        color = MaterialTheme.colorScheme.onSurface,
        letterSpacing = (-2).sp,
        modifier = modifier
    )
}
