package app.morning.glory.ui.home

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Source-level guards for the Dismiss lock page and the Measure sheet (a JVM test cannot drive Compose). */
class DismissLockViewSourceTest {

    private val root = File("src/main/java/app/morning/glory/ui/home")
    private val page = File(root, "DismissLockView.kt").readText()
    private val sheet = File(root, "components/sheets/MeasureStepsSheet.kt").readText()
    private val settings = File(root, "SettingsView.kt").readText()

    @Test
    fun everyChoiceIsSavedStraightAway() {
        assertTrue(page.contains("AppPreferences.lockMode = new"))
        assertTrue(page.contains("AppPreferences.stepGoal = goal"))
    }

    @Test
    fun choosingStepsAsksForThePhysicalActivityPermissionFirst() {
        assertTrue(page.contains("Manifest.permission.ACTIVITY_RECOGNITION"))
        assertTrue(page.contains("fun chooseSteps()"))
        // Steps only become the lock once the permission is there (granted now, or after the dialog / settings).
        assertTrue(page.contains("if (granted) chooseMode(LockMode.STEPS) else denials += 1"))
        assertTrue(page.contains("if (permissionGranted && wantsSteps) chooseMode(LockMode.STEPS)"))
    }

    @Test
    fun aPhoneWithoutAStepSensorIsNotOfferedSteps() {
        assertTrue(page.contains("it != LockMode.STEPS || hasSensor"))
    }

    @Test
    fun theLockIsPickedFromThreeTilesAndTheStepsAreSetWithButtonsAndPresets() {
        assertTrue(page.contains("LockTiles("))
        assertTrue(page.contains("StepGoal.PRESETS.forEach"))
        assertTrue(page.contains("StepGoal.nudge(goal, -1)"))
        // No slider: the goal can be any size, and the buttons and presets reach it.
        assertFalse(page.contains("Slider("))
    }

    @Test
    fun theQrPartIsTheExistingManager() {
        assertTrue(page.contains("QRCodeManager()"))
    }

    @Test
    fun thePageHasNoAlarmScreenPreview() {
        assertFalse(page.contains("AlarmScreen("))
        assertFalse(page.contains("AlarmActivity"))
    }

    @Test
    fun aMeasuredWalkIsUsedExactlyAndOnlyFromTenSteps() {
        assertTrue(page.contains("StepGoal.fromMeasured(steps)"))
        assertTrue(sheet.contains("StepGoal.canUseMeasured(steps)"))
        // The sheet hands over the count as walked; nothing rounds it on the way.
        assertTrue(sheet.contains("onUse(steps)"))
    }

    @Test
    fun theMeasureSheetCountsOnlyWhileItIsOpen() {
        assertTrue(sheet.contains("counter.start()"))
        assertTrue(sheet.contains("onDispose { counter.stop() }"))
    }

    @Test
    fun settingsOpensTheDismissLockPageInsteadOfASheet() {
        assertTrue(settings.contains("onOpenDismissLock"))
        assertFalse(settings.contains("QRSheet"))
        assertFalse(settings.contains("QRCodeManagerSheetBody"))
    }
}
