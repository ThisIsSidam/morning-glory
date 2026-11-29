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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import app.morning.glory.core.lock.AlarmLock
import app.morning.glory.core.lock.StepProgress
import app.morning.glory.core.lock.StepsAvailability
import app.morning.glory.core.service.AlarmService
import app.morning.glory.core.utils.AppPreferences
import app.morning.glory.shared.components.animationsEnabled
import app.morning.glory.shared.logo.MorningGloryLogo
import app.morning.glory.ui.qr_scanner.rememberQrScanLauncher
import kotlinx.coroutines.delay

/**
 * The screen shown while an alarm rings: a backdrop, the Morning Glory mark, the clock and the
 * stop and snooze buttons. Only the backdrop is the user's choice (see [style]); everything is
 * drawn with theme colours, and the caller wraps it in the dark theme so the light text is always
 * readable.
 *
 * What stops the alarm comes from [lock]:
 * - none: a "Stop" button;
 * - a QR code: "Scan to dismiss", and only a matching code stops the alarm;
 * - steps: no button at all, the alarm stops by itself once the steps are walked, with a route to the
 *   blooming logo in the middle of the screen and a line that changes as the walk goes on, never the
 *   count. If the steps cannot be counted (see
 *   [AlarmLock.StepsUnavailable], or [progress] reporting a failure) it falls back to "Stop" and a note.
 *
 * [imageStamp] only needs to change when the saved custom image was replaced.
 */
@Composable
fun AlarmScreen(
    style: AlarmScreenStyle,
    lock: AlarmLock,
    onDismiss: () -> Unit = {},
    onSnooze: () -> Unit,
    snoozeCount: Int,
    imageStamp: Long = 0L,
    progress: StepProgress = AlarmService.progress
) {
    val animate = animationsEnabled()
    val countingFailed by progress.failed.collectAsState()
    val effectiveLock = if (lock is AlarmLock.Steps && countingFailed) {
        AlarmLock.StepsUnavailable(StepsAvailability.NO_SENSOR)
    } else {
        lock
    }

    val stop: StopAction? = when (effectiveLock) {
        is AlarmLock.Qr -> {
            val context = LocalContext.current
            val startScan = rememberQrScanLauncher { contents ->
                if (effectiveLock.code == contents) {
                    onDismiss()
                } else {
                    Log.d("QRScannerScreen", "QR Code did not match: $contents")
                    context.toast("QR Code did not match the alarm code.")
                }
            }
            StopAction(
                label = "Scan to dismiss",
                iconRes = R.drawable.outline_qr_code_2_24,
                onActivate = startScan
            )
        }

        is AlarmLock.Steps -> null

        AlarmLock.None, is AlarmLock.StepsUnavailable -> StopAction(
            label = "Stop",
            iconRes = R.drawable.round_cancel_24,
            onActivate = onDismiss
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AlarmBackdrop(style = style, imageStamp = imageStamp, animate = animate)
        if (animate && effectiveLock is AlarmLock.Steps) AlarmMotes()

        AlarmScreenLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .padding(vertical = 48.dp),
            indicator = { AlarmIndicator() },
            clock = { AlarmClock() },
            middle = when (effectiveLock) {
                is AlarmLock.Steps -> ({ StepsMiddle(effectiveLock.goal, progress, animate, onDismiss) })
                is AlarmLock.StepsUnavailable -> ({
                    AlarmNote(
                        text = stepsUnavailableNote(effectiveLock.reason),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                })

                else -> null
            },
            controls = {
                AlarmControls(
                    stop = stop,
                    canSnooze = snoozeCount < AppPreferences.maxSnoozeCount,
                    onSnooze = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                )
            }
        )
    }
}

/** How long "Good morning" stays up before the alarm stops. */
private const val DONE_SHOWN_MILLIS = 1_200L

@Composable
private fun StepsMiddle(goal: Int, progress: StepProgress, animate: Boolean, onDismiss: () -> Unit) {
    val steps by progress.steps.collectAsState()
    val done by progress.goalReached.collectAsState()

    // The service has already silenced the alarm; this is only the moment to read "Good morning".
    LaunchedEffect(done) {
        if (done) {
            delay(DONE_SHOWN_MILLIS)
            onDismiss()
        }
    }

    StepsPanel(steps = steps, goal = goal, done = done, animate = animate)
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
