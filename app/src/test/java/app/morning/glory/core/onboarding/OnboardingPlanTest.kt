package app.morning.glory.core.onboarding

import app.morning.glory.core.onboarding.OnboardingPlan.stepsFor
import app.morning.glory.core.onboarding.OnboardingStep.ALL_SET
import app.morning.glory.core.onboarding.OnboardingStep.BATTERY
import app.morning.glory.core.onboarding.OnboardingStep.FULL_SCREEN
import app.morning.glory.core.onboarding.OnboardingStep.NOTIFICATIONS
import app.morning.glory.core.onboarding.OnboardingStep.WELCOME
import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingPlanTest {

    private fun snap(sdk: Int, notifications: Boolean, fullScreen: Boolean, battery: Boolean) =
        PermissionSnapshot(
            sdkInt = sdk,
            notificationsGranted = notifications,
            fullScreenAllowed = fullScreen,
            batteryUnrestricted = battery
        )

    @Test
    fun allGranted_returnsEmpty() =
        assertEquals(emptyList<OnboardingStep>(), stepsFor(snap(35, true, true, true)))

    @Test
    fun freshInstall_api35_everyStepInOrder() = assertEquals(
        listOf(WELCOME, NOTIFICATIONS, FULL_SCREEN, BATTERY, ALL_SET),
        stepsFor(snap(35, false, false, false))
    )

    @Test
    fun api32_hasNoNotificationOrFullScreenStep() = assertEquals(
        listOf(WELCOME, BATTERY, ALL_SET),
        stepsFor(snap(32, false, false, false))
    )

    @Test
    fun api33_hasNoFullScreenStep() = assertEquals(
        listOf(WELCOME, NOTIFICATIONS, BATTERY, ALL_SET),
        stepsFor(snap(33, false, false, false))
    )

    @Test
    fun grantedStepsAreOmitted() = assertEquals(
        listOf(WELCOME, BATTERY, ALL_SET),
        stepsFor(snap(35, true, true, false))
    )

    @Test
    fun api26_onlyBatteryMissing() = assertEquals(
        listOf(WELCOME, BATTERY, ALL_SET),
        stepsFor(snap(26, true, true, false))
    )
}
