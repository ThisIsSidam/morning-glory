package app.morning.glory.ui.onboarding

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.morning.glory.core.extensions.batteryOptimizationIntent
import app.morning.glory.core.extensions.fullScreenIntentSettingsIntent
import app.morning.glory.core.onboarding.OnboardingStep

/**
 * First-run flow: a welcome page, then one page per permission that is still missing, then a
 * closing page. [steps] comes from `OnboardingPlan.stepsFor` and is fixed for the whole run.
 */
@Composable
fun OnboardingScreen(steps: List<OnboardingStep>, onFinish: () -> Unit) {
    if (steps.isEmpty()) {
        LaunchedEffect(Unit) { onFinish() }
        return
    }

    val context = LocalContext.current
    var index by rememberSaveable { mutableIntStateOf(0) }
    val lastIndex = steps.lastIndex

    fun next() {
        if (index < lastIndex) index++
    }

    fun back() {
        if (index > 0) index--
    }

    BackHandler(enabled = index > 0) { back() }

    // Whatever the outcome of a request, the user chose to engage, so move on.
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { next() }
    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { next() }

    fun openSettings(intent: Intent) {
        try {
            settingsLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            next()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        AnimatedContent(
            targetState = index.coerceIn(0, lastIndex),
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally { it } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it } + fadeOut())
                } else {
                    (slideInHorizontally { -it } + fadeIn()) togetherWith
                            (slideOutHorizontally { it } + fadeOut())
                }
            },
            label = "onboarding"
        ) { page ->
            val stepLabel = "Step ${page + 1} of ${steps.size}"

            when (steps[page]) {
                OnboardingStep.WELCOME -> WelcomePage(stepLabel = stepLabel, onBegin = ::next)

                OnboardingStep.NOTIFICATIONS -> OnboardingPage(
                    icon = Icons.Default.Notifications,
                    stepLabel = stepLabel,
                    title = "Allow notifications",
                    body = "Your alarm needs notifications to wake you and show the dismiss screen."
                ) {
                    PermissionBottomBar(
                        onBack = ::back,
                        onSkip = ::next,
                        onAllow = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                next()
                            }
                        }
                    )
                }

                OnboardingStep.FULL_SCREEN -> OnboardingPage(
                    icon = Icons.Default.ScreenLockPortrait,
                    stepLabel = stepLabel,
                    title = "Show alarm over lock screen",
                    body = "Let the alarm open its full screen over your lock screen."
                ) {
                    PermissionBottomBar(
                        onBack = ::back,
                        onSkip = ::next,
                        onAllow = { openSettings(context.fullScreenIntentSettingsIntent()) }
                    )
                }

                OnboardingStep.BATTERY -> OnboardingPage(
                    icon = Icons.Default.BatteryChargingFull,
                    stepLabel = stepLabel,
                    title = "Keep alarms on time",
                    body = "Stop the system from delaying your alarm to save power."
                ) {
                    PermissionBottomBar(
                        onBack = ::back,
                        onSkip = ::next,
                        onAllow = { openSettings(context.batteryOptimizationIntent()) }
                    )
                }

                OnboardingStep.ALL_SET -> OnboardingPage(
                    icon = Icons.Default.Check,
                    stepLabel = stepLabel,
                    title = "You're all set",
                    body = "Set a sleep or nap alarm from the home screen. " +
                            "You can change any of this later in Settings."
                ) {
                    OnboardingBackButton(::back)
                    Button(
                        onClick = onFinish,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Text("Finish", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
