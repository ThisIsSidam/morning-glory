package app.morning.glory.ui.alarm

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.morning.glory.core.lock.StepsAvailability

/** Why the alarm falls back to a plain Stop button. */
fun stepsUnavailableNote(reason: StepsAvailability): String = when (reason) {
    StepsAvailability.NO_PERMISSION ->
        "Steps can't be counted right now (Physical activity is off for Morning Glory), so Stop works as normal."

    else -> "Steps can't be counted on this phone right now, so Stop works as normal."
}

private const val LINE_IN_MILLIS = 320
private const val LINE_OUT_MILLIS = 180

/**
 * How a line of text gives way to the next: the new one rises into place while the old one lifts away.
 * With system animations off the text is simply swapped.
 */
fun lineTransition(animate: Boolean): ContentTransform {
    if (!animate) return EnterTransition.None togetherWith ExitTransition.None
    val enter = slideInVertically(tween(LINE_IN_MILLIS, easing = FastOutSlowInEasing)) { it / 2 } +
            fadeIn(tween(LINE_IN_MILLIS, delayMillis = LINE_OUT_MILLIS / 2))
    val exit = slideOutVertically(tween(LINE_OUT_MILLIS)) { -it / 2 } + fadeOut(tween(LINE_OUT_MILLIS))
    return ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        sizeTransform = SizeTransform(clip = false)
    )
}

/**
 * The middle of the Steps alarm screen: the route to the flower, and under it one line that changes as
 * the walk goes on (see [StepsMessages.alarm]), rising in as it changes. Neither shows the steps walked;
 * the goal is on the route. When the goal is reached the line becomes "Good morning".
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
    val message = StepsMessages.alarm(steps, goal, done)

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = message
            liveRegion = LiveRegionMode.Polite
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepsRoute(steps = steps, goal = goal, done = done, animate = animate, modifier = Modifier.padding(horizontal = 8.dp))
        Spacer(modifier = Modifier.size(8.dp))
        AnimatedContent(
            targetState = message,
            transitionSpec = { lineTransition(animate) },
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp),
            label = "steps message"
        ) { line ->
            Text(
                text = line,
                fontSize = if (line == StepsMessages.DONE) 28.sp else 16.sp,
                fontWeight = if (line == StepsMessages.DONE) FontWeight.Medium else FontWeight.Normal,
                textAlign = TextAlign.Center,
                color = colors.onSurface
            )
        }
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
