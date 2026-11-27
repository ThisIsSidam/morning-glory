package app.morning.glory.ui.alarm

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.morning.glory.core.lock.StepsAvailability

/** The line under the trail, by what the walk has reached. */
fun stepsHint(steps: Int, done: Boolean): String = when {
    done -> ""
    steps <= 0 -> "Get up and walk to stop the alarm"
    else -> "Keep walking"
}

/** Why the alarm falls back to a plain Stop button. */
fun stepsUnavailableNote(reason: StepsAvailability): String = when (reason) {
    StepsAvailability.NO_PERMISSION ->
        "Steps can't be counted right now (Physical activity is off for Morning Glory), so Stop works as normal."

    else -> "Steps can't be counted on this phone right now, so Stop works as normal."
}

/**
 * The middle of the Steps alarm screen: the footprint trail with the count in the gap at its
 * middle, and one line under it. When the goal is reached the count gives way to "Good morning".
 */
@Composable
fun StepsPanel(
    steps: Int,
    goal: Int,
    done: Boolean,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val state = TrailState.of(steps, done)
    val summary = if (done) "Goal reached" else "$steps of $goal steps"

    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = summary },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepTrailWithCount(
            steps = steps,
            state = state,
            color = if (done) colors.tertiary else colors.onSurface,
            animate = animate
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (done) {
                    Text(
                        text = "Good morning",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface
                    )
                    Text(text = "Stopping the alarm", fontSize = 14.sp, color = colors.onSurface)
                } else {
                    Text(text = "$steps", fontSize = 56.sp, fontWeight = FontWeight.Light, color = colors.onSurface)
                    Text(text = "of $goal steps", fontSize = 14.sp, color = colors.onSurface.copy(alpha = 0.88f))
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        // Always there, so the panel keeps its height when the line goes away.
        Text(
            text = stepsHint(steps, done).ifEmpty { " " },
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            color = colors.onSurface,
            modifier = Modifier.alpha(if (done) 0f else 1f)
        )
    }
}

/** A short note on a dim card, for when Steps cannot be counted. */
@Composable
fun AlarmNote(text: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.scrim.copy(alpha = 0.28f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(20.dp)
        )
        Text(text = text, fontSize = 15.sp, color = colors.onSurface)
    }
}
