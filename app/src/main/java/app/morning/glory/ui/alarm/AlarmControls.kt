package app.morning.glory.ui.alarm

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * What the main control does. For an ordinary alarm it stops it; for a sleep alarm with a QR code
 * it opens the scanner instead ("Scan to dismiss"), and only a matching code stops the alarm.
 */
data class StopAction(
    val label: String,
    @DrawableRes val iconRes: Int,
    val onActivate: () -> Unit
)

/**
 * The stop and snooze buttons. Stop is the bright button and Snooze the quiet one, so the main action
 * leads. [stop] is null when the lock stops the alarm itself (walking the steps), leaving only
 * Snooze; Snooze is hidden once [canSnooze] is false.
 */
@Composable
fun AlarmControls(
    stop: StopAction?,
    canSnooze: Boolean,
    onSnooze: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (stop != null) {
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
        }

        if (canSnooze) {
            if (stop != null) Spacer(modifier = Modifier.height(16.dp))
            FilledTonalButton(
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
}

private fun Modifier.pillSize(): Modifier = this
    .height(60.dp)
    .widthIn(min = 200.dp, max = 360.dp)
    .fillMaxWidth(0.85f)
