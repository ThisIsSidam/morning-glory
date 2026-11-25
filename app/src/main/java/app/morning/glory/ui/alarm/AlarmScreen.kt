package app.morning.glory.ui.alarm

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.morning.glory.R
import app.morning.glory.core.alarmscreen.AlarmScreenStyle
import app.morning.glory.core.extensions.toast
import app.morning.glory.core.utils.AlarmType
import app.morning.glory.core.utils.AppPreferences
import app.morning.glory.shared.components.animationsEnabled
import app.morning.glory.shared.logo.MorningGloryLogo
import app.morning.glory.ui.qr_scanner.rememberQrScanLauncher

/**
 * The screen shown while an alarm rings: a backdrop, the Morning Glory mark, the clock and the
 * stop and snooze controls, all in the [style] the user chose in Settings. Everything is drawn
 * with theme colours; the caller wraps it in the dark theme so the light text is always readable.
 *
 * A sleep alarm with a QR code set replaces Stop with "Scan to dismiss" in every control style.
 * [imageStamp] only needs to change when the saved custom image was replaced.
 */
@Composable
fun AlarmScreen(
    alarmType: AlarmType,
    style: AlarmScreenStyle,
    onDismiss: () -> Unit = {},
    onSnooze: () -> Unit,
    snoozeCount: Int,
    imageStamp: Long = 0L
) {
    val context = LocalContext.current
    val alarmCode = remember { AppPreferences.alarmCode }
    val animate = animationsEnabled()

    val stop = if (alarmCode != null && alarmType == AlarmType.SLEEP) {
        val startScan = rememberQrScanLauncher { contents ->
            if (alarmCode == contents) {
                onDismiss()
            } else {
                Log.d("QRScannerScreen", "QR Code did not match: $contents")
                context.toast("QR Code did not match the alarm code.")
            }
        }
        StopAction(
            label = "Scan to dismiss",
            shortLabel = "Scan",
            slideLabel = "Slide to scan",
            iconRes = R.drawable.outline_qr_code_2_24,
            onActivate = startScan
        )
    } else {
        StopAction(
            label = "Stop",
            shortLabel = "Stop",
            slideLabel = "Slide to stop",
            iconRes = R.drawable.round_cancel_24,
            onActivate = onDismiss
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AlarmBackdrop(style = style, imageStamp = imageStamp, animate = animate)

        AlarmScreenLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .padding(vertical = 48.dp),
            indicator = { AlarmIndicator() },
            clock = {
                AlarmClock(
                    style = style.clock,
                    animate = animate
                )
            },
            controls = {
                AlarmControls(
                    style = style.controls,
                    stop = stop,
                    canSnooze = snoozeCount < AppPreferences.maxSnoozeCount,
                    onSnooze = onSnooze,
                    animate = animate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                )
            }
        )
    }
}

@Composable
fun AlarmIndicator() {
    val color = MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        MorningGloryLogo(
            wedge = color,
            heart = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .size(22.dp)
                .semantics { contentDescription = "Alarm Active" }
        )

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = "Morning Glory",
            fontSize = 18.sp,
            color = color,
            fontWeight = FontWeight.Medium,
        )
    }
}
