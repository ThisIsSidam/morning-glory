package app.morning.glory

import app.morning.glory.core.audio.AlarmVolume
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.morning.glory.core.extensions.permissionSnapshot
import app.morning.glory.core.launchericon.LauncherIconSwitcher
import app.morning.glory.core.notifications.NotificationChannelType
import app.morning.glory.core.onboarding.OnboardingPlan
import app.morning.glory.core.onboarding.OnboardingStep
import app.morning.glory.core.service.AlarmService
import app.morning.glory.core.utils.AppAlarmManager
import app.morning.glory.core.utils.AppPreferences
import app.morning.glory.ui.alarm.AlarmActivity
import app.morning.glory.ui.home.HomeScreen
import app.morning.glory.ui.onboarding.OnboardingScreen
import app.morning.glory.ui.splash.MorningGlorySplash
import app.morning.glory.ui.theme.MorningGloryTheme

class MainActivity : ComponentActivity() {
    /** Fixed for the whole onboarding run, so granting a permission mid-flow cannot shift pages. */
    private var onboardingSteps: List<OnboardingStep> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        // The system's splash window is just the app's background. When the app has drawn it fades away,
        // uncovering the animated splash (MorningGlorySplash) that starts on the same background.
        installSplashScreen().setOnExitAnimationListener { splash ->
            splash.view.animate().alpha(0f).setDuration(SYSTEM_SPLASH_FADE_MILLIS).withEndAction { splash.remove() }.start()
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        AppPreferences.init(this)

        if (AlarmService.isRunning) {
            val alarmType = AlarmService.activeAlarmType
            val snoozeCount = AlarmService.activeSnoozeCount
            if (alarmType != null) {
                val alarmIntent = Intent(this, AlarmActivity::class.java).apply {
                    putExtra(AppAlarmManager.ALARM_TYPE_EXTRA_KEY, alarmType.name)
                    putExtra(AppAlarmManager.SNOOZE_COUNT_EXTRA_KEY, snoozeCount)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(alarmIntent)
                finish()
                return
            }
        }

        NotificationChannelType.createAllChannels(this)

        // Opening the app is a free chance to repair the alarm: it is registered with the system
        // again, and a daily alarm that lost its next day gets one.
        AppAlarmManager.restoreAlarms(this, ringIfJustMissed = false)
        // A ring the system killed never put the alarm volume back.
        if (!AlarmService.isRunning) AlarmVolume.restore(this)

        onboardingSteps = resolveOnboardingSteps(savedInstanceState)

        setContent {
            MorningGloryTheme {
                var showOnboarding by rememberSaveable { mutableStateOf(onboardingSteps.isNotEmpty()) }
                // Saved, so a rotation or a restore after the app was killed does not play it again.
                var showSplash by rememberSaveable { mutableStateOf(true) }

                Box {
                    if (showOnboarding) {
                        OnboardingScreen(
                            steps = onboardingSteps,
                            onFinish = {
                                AppPreferences.onboardingCompleted = true
                                showOnboarding = false
                            }
                        )
                    } else {
                        HomeScreen()
                    }
                    if (showSplash) MorningGlorySplash(onFinished = { showSplash = false })
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // The launcher icon follows the Material colours setting; switching it while the app is on
        // screen can close the app on some launchers, so it waits until the user has left.
        if (!isChangingConfigurations && AppPreferences.isInitialized) {
            LauncherIconSwitcher.sync(this)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(
            STATE_ONBOARDING_STEPS,
            ArrayList(onboardingSteps.map { it.name })
        )
    }

    /**
     * The onboarding pages for this run: none once onboarding has been completed; the list saved
     * before a rotation or process death if there is one; otherwise whatever the device still
     * needs. If nothing is needed there is nothing to show, so onboarding counts as completed.
     */
    private fun resolveOnboardingSteps(savedInstanceState: Bundle?): List<OnboardingStep> {
        if (AppPreferences.onboardingCompleted) return emptyList()

        val restored = savedInstanceState?.getStringArrayList(STATE_ONBOARDING_STEPS)
            ?.mapNotNull { name -> OnboardingStep.entries.firstOrNull { it.name == name } }

        val steps = restored ?: OnboardingPlan.stepsFor(permissionSnapshot())
        if (steps.isEmpty()) {
            AppPreferences.onboardingCompleted = true
        }
        return steps
    }

    private companion object {
        const val STATE_ONBOARDING_STEPS = "onboarding_steps"
        const val SYSTEM_SPLASH_FADE_MILLIS = 150L
    }
}
