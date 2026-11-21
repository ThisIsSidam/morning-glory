package app.morning.glory.core.onboarding

enum class OnboardingStep { WELCOME, NOTIFICATIONS, FULL_SCREEN, BATTERY, ALL_SET }

/** What the device currently allows, as plain values so the plan can be tested on the JVM. */
data class PermissionSnapshot(
    val sdkInt: Int,
    val notificationsGranted: Boolean,
    val fullScreenAllowed: Boolean,
    val batteryUnrestricted: Boolean
)

object OnboardingPlan {
    private const val API_NOTIFICATION_PERMISSION = 33
    private const val API_FULL_SCREEN_ACCESS = 34

    /**
     * The onboarding pages to show, in order. Permission pages appear only on Android versions
     * that have the permission and only while it is missing. If no permission page applies the
     * list is empty, meaning onboarding is skipped entirely.
     */
    fun stepsFor(snapshot: PermissionSnapshot): List<OnboardingStep> {
        val permissionSteps = buildList {
            if (snapshot.sdkInt >= API_NOTIFICATION_PERMISSION && !snapshot.notificationsGranted) {
                add(OnboardingStep.NOTIFICATIONS)
            }
            if (snapshot.sdkInt >= API_FULL_SCREEN_ACCESS && !snapshot.fullScreenAllowed) {
                add(OnboardingStep.FULL_SCREEN)
            }
            if (!snapshot.batteryUnrestricted) {
                add(OnboardingStep.BATTERY)
            }
        }

        return if (permissionSteps.isEmpty()) {
            emptyList()
        } else {
            listOf(OnboardingStep.WELCOME) + permissionSteps + OnboardingStep.ALL_SET
        }
    }
}
