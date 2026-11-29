package app.morning.glory.ui.home.components.sheets

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.morning.glory.core.lock.StepCounter
import app.morning.glory.core.lock.StepGoal
import app.morning.glory.shared.components.animationsEnabled
import app.morning.glory.ui.alarm.EndlessRoute
import app.morning.glory.ui.alarm.MeasureHint
import app.morning.glory.ui.alarm.StepsMessages
import app.morning.glory.ui.alarm.lineTransition

/**
 * "Measure the steps": the user walks from the bed to where they want to be awake and the phone
 * counts. Counting starts as soon as the sheet opens and stops when it closes. A dot walks an endless
 * route (so the walk can be as long as they like), the line under it changes as the walk goes on and
 * the button says roughly how far, never exactly. After a very long walk the line turns into a joke.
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
    val hint = if (sensorFailed) {
        MeasureHint("This phone's step sensor could not be started.", easterEgg = false)
    } else {
        StepsMessages.measure(steps)
    }

    // The button greys out and lights up smoothly rather than switching.
    val container by animateColorAsState(
        targetValue = if (canUse) colors.primary else colors.surfaceContainerHighest,
        animationSpec = tween(if (animate) BUTTON_COLOUR_MILLIS else 0),
        label = "use button"
    )
    val content by animateColorAsState(
        targetValue = if (canUse) colors.onPrimary else colors.onSurfaceVariant,
        animationSpec = tween(if (animate) BUTTON_COLOUR_MILLIS else 0),
        label = "use button text"
    )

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

        Spacer(modifier = Modifier.height(16.dp))
        EndlessRoute(steps = steps, animate = animate, modifier = Modifier.widthIn(max = 320.dp))
        Spacer(modifier = Modifier.height(12.dp))

        // The line is said politely to a screen reader, and the jokes are plain text like the rest.
        AnimatedContent(
            targetState = hint,
            transitionSpec = { lineTransition(animate) },
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            label = "measure hint"
        ) { line ->
            Text(
                text = line.text,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = if (line.easterEgg) FontStyle.Italic else FontStyle.Normal,
                color = if (line.easterEgg) colors.tertiary else colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { onUse(steps) },
            enabled = canUse,
            colors = ButtonDefaults.buttonColors(
                containerColor = container,
                contentColor = content,
                disabledContainerColor = container,
                disabledContentColor = content
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            // The rough count rolls to its next value, only every five steps.
            AnimatedContent(
                targetState = StepsMessages.measureButton(steps, canUse),
                transitionSpec = { lineTransition(animate) },
                contentAlignment = Alignment.Center,
                label = "use button label"
            ) { label -> Text(label) }
        }
        TextButton(onClick = onCancel) { Text("Cancel") }
    }
}

private const val BUTTON_COLOUR_MILLIS = 300
