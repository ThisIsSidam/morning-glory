package app.morning.glory.ui.alarm

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.morning.glory.core.alarmscreen.ControlsStyle

/**
 * What the main control does. For an ordinary alarm it stops it; for a sleep alarm with a QR code
 * it opens the scanner instead ("Scan to dismiss"), and only a matching code stops the alarm.
 */
data class StopAction(
    val label: String,
    val shortLabel: String,
    val slideLabel: String,
    @DrawableRes val iconRes: Int,
    val onActivate: () -> Unit
)

/** The stop and snooze controls in one of the three styles. Snooze is hidden once [canSnooze] is false. */
@Composable
fun AlarmControls(
    style: ControlsStyle,
    stop: StopAction,
    canSnooze: Boolean,
    onSnooze: () -> Unit,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        when (style) {
            ControlsStyle.PILLS -> PillControls(stop, canSnooze, onSnooze)
            ControlsStyle.SLIDE -> SlideControls(stop, canSnooze, onSnooze, animate)
            ControlsStyle.ROUND -> RoundControls(stop, canSnooze, onSnooze, animate)
        }
    }
}

private fun Modifier.pillSize(): Modifier = this
    .height(60.dp)
    .widthIn(min = 200.dp, max = 360.dp)
    .fillMaxWidth(0.85f)

@Composable
private fun PillControls(stop: StopAction, canSnooze: Boolean, onSnooze: () -> Unit) {
    Button(
        onClick = stop.onActivate,
        modifier = Modifier
            .pillSize()
            .clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp)
    ) {
        Icon(
            painter = painterResource(id = stop.iconRes),
            contentDescription = null,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(stop.label, fontSize = 18.sp)
    }

    if (canSnooze) {
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onSnooze,
            modifier = Modifier
                .pillSize()
                .clip(RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Snooze,
                contentDescription = "Snooze alarm icon",
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Snooze", fontSize = 18.sp)
        }
    }
}

@Composable
private fun SlideControls(stop: StopAction, canSnooze: Boolean, onSnooze: () -> Unit, animate: Boolean) {
    SlideToStop(label = stop.slideLabel, animate = animate, onComplete = stop.onActivate)
    if (canSnooze) {
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = onSnooze, modifier = Modifier.height(52.dp)) {
            Icon(imageVector = Icons.Filled.Snooze, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Snooze", fontSize = 18.sp)
        }
    }
}

@Composable
private fun RoundControls(stop: StopAction, canSnooze: Boolean, onSnooze: () -> Unit, animate: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        if (animate) {
            val pulse by rememberInfiniteTransition(label = "stop pulse").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1_800, easing = LinearOutSlowInEasing)),
                label = "stop pulse progress"
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val scale = 1f + 0.35f * pulse
                        scaleX = scale
                        scaleY = scale
                        alpha = 0.55f * (1f - pulse)
                    }
                    .background(colors.primary, CircleShape)
            )
        }
        Surface(
            onClick = stop.onActivate,
            shape = CircleShape,
            color = colors.primary,
            contentColor = colors.onPrimary,
            modifier = Modifier.matchParentSize()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(id = stop.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp)
                )
                Text(stop.shortLabel, fontSize = 22.sp)
            }
        }
    }

    if (canSnooze) {
        Spacer(modifier = Modifier.height(32.dp))
        FilledTonalButton(
            onClick = onSnooze,
            modifier = Modifier.height(52.dp)
        ) {
            Icon(imageVector = Icons.Filled.Snooze, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Snooze", fontSize = 18.sp)
        }
    }
}
