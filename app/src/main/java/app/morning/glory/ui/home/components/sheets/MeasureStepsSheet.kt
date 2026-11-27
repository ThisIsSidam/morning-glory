package app.morning.glory.ui.home.components.sheets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.morning.glory.core.lock.StepCounter
import app.morning.glory.core.lock.StepGoal
import app.morning.glory.shared.components.animationsEnabled
import app.morning.glory.ui.alarm.StepTrailWithCount
import app.morning.glory.ui.alarm.TrailState

/**
 * "Measure the steps": the user walks from the bed to where they want to be awake and the phone
 * counts. Counting starts as soon as the sheet opens and stops when it closes. The footprint trail
 * is the one the alarm screen shows, so what happens here is what the alarm will ask for.
 * [onUse] gets the exact number walked; the button only works from [StepGoal.MIN_MEASURED] steps.
 */
@Composable
fun MeasureStepsSheetBody(onUse: (walked: Int) -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val animate = animationsEnabled()
    var steps by remember { mutableIntStateOf(0) }
    var sensorFailed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val counter = StepCounter(context) { steps = it }
        if (!counter.start()) sensorFailed = true
        onDispose { counter.stop() }
    }

    val colors = MaterialTheme.colorScheme
    val canUse = StepGoal.canUseMeasured(steps)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 16.dp)
    ) {
        Text(
            text = "Measure the steps",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "Walk from your bed to where you want to be awake.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))
        StepTrailWithCount(
            steps = steps,
            state = TrailState.of(steps, done = false),
            color = colors.primary,
            animate = animate
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "$steps", fontSize = 56.sp, fontWeight = FontWeight.Light, color = colors.primary)
                Text(text = "steps", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = when {
                sensorFailed -> "This phone's step sensor could not be started."
                steps == 0 -> "Start walking. We're counting."
                else -> "Stop when you're where you want to be awake."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { onUse(steps) },
            enabled = canUse,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(if (canUse) "Stop and use $steps steps" else "Stop and use steps")
        }
        TextButton(onClick = onCancel) { Text("Cancel") }
    }
}
