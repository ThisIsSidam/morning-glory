package app.morning.glory.ui.alarm

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guards (a JVM test cannot render Compose or start an Activity) for the customizable
 * alarm screen: the alarm must keep behaving like an alarm, and the preview must stay silent.
 */
class AlarmScreenSourceTest {

    private val dir = File("src/main/java/app/morning/glory/ui/alarm")
    private val screen get() = File(dir, "AlarmScreen.kt").readText()
    private val activity get() = File(dir, "AlarmActivity.kt").readText()
    private val controls get() = File(dir, "AlarmControls.kt").readText()

    @Test
    fun screenStillDismissesWithTheQrCodeAndHonoursTheSnoozeLimit() {
        assertTrue(screen.contains("rememberQrScanLauncher"))
        assertTrue(screen.contains("is AlarmLock.Qr ->"))
        assertTrue(screen.contains("effectiveLock.code == contents"))
        assertTrue(screen.contains("snoozeCount < AppPreferences.maxSnoozeCount"))
    }

    @Test
    fun theLockIsDecidedByTheCallerSoAPreviewNeverAsksForAScanOrSteps() {
        // AlarmScreen no longer reads the QR code or the lock mode itself.
        assertFalse(screen.contains("AppPreferences.alarmCode"))
        assertFalse(screen.contains("AppPreferences.lockMode"))
        assertTrue(activity.contains("if (isPreview) AlarmLock.None else AlarmLocks.current(this, alarmType)"))
    }

    @Test
    fun stepsThatCannotBeCountedFallBackToAPlainStopWithANote() {
        assertTrue(screen.contains("is AlarmLock.StepsUnavailable"))
        assertTrue(screen.contains("AlarmLock.None, is AlarmLock.StepsUnavailable -> StopAction("))
        assertTrue("a sensor that fails once ringing must not trap the user", screen.contains("countingFailed"))
        assertTrue(screen.contains("stepsUnavailableNote("))
    }

    @Test
    fun theStepsLockHasNoStopButtonBecauseWalkingStopsTheAlarm() {
        assertTrue(screen.contains("is AlarmLock.Steps -> null"))
        assertTrue(screen.contains("onDismiss()"))
    }

    @Test
    fun screenIsBuiltFromTheStyle() {
        assertTrue(screen.contains("AlarmBackdrop("))
        assertTrue(screen.contains("AlarmClock()"))
        assertTrue(screen.contains("AlarmControls("))
    }

    @Test
    fun theClockAndButtonsAreFixed() {
        for (name in listOf("ClockStyle", "ControlsStyle", "SlideToStop", "StackedDigits", "RoundControls")) {
            val offenders = dir.listFiles { f -> f.extension == "kt" }.orEmpty()
                .filter { it.readText().contains(name) }.map { it.name }
            assertEquals(name, emptyList<String>(), offenders)
        }
    }

    @Test
    fun snoozeIsTheQuietButtonAndStopTheBrightOne() {
        assertTrue(controls.contains("FilledTonalButton("))
        val tonal = Regex("""FilledTonalButton\(""").findAll(controls).count()
        val bright = Regex("""(?<![A-Za-z])Button\(""").findAll(controls).count()
        assertEquals("one bright button: Stop, or Scan to dismiss", 1, bright)
        assertEquals("one quiet button: Snooze", 1, tonal)
    }

    @Test
    fun alarmScreenIsAlwaysDarkWithLightSystemBarIcons() {
        assertTrue(activity.contains("MorningGloryTheme(darkTheme = true)"))
        assertTrue(activity.contains("SystemBarStyle.dark("))
    }

    @Test
    fun previewNeverTouchesTheAlarmService() {
        assertTrue("the service must not be bound in a preview", activity.contains("if (isPreview) return"))
        assertTrue(
            "the lock-screen flags must not be set in a preview",
            activity.contains("if (!isPreview) turnScreenOnAndShowWhenLocked()")
        )
        val guardedCalls = Regex("""if \(!isPreview && isBound\) \{\s*alarmService\.""").findAll(activity).count()
        val allCalls = Regex("""alarmService\.(dismissAlarm|snoozeAndDismissAlarm)""").findAll(activity).count()
        assertEquals("every stop/snooze call must be guarded", allCalls, guardedCalls)
        assertEquals(2, allCalls)
    }

    @Test
    fun previewExtraKeyIsPublicForSettings() {
        assertTrue(activity.contains("const val PREVIEW_EXTRA_KEY"))
    }

    @Test
    fun noColourLiteralsInTheAlarmScreen() {
        val literal = Regex("""Color\(\s*0x|Color\.(White|Black|Red|Green|Blue|Gray|Yellow|Cyan|Magenta)\b|colorResource|R\.color\.""")
        val offenders = dir.listFiles { f -> f.extension == "kt" }.orEmpty()
            .filter { literal.containsMatchIn(it.readText()) }.map { it.name }
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun patternsAnimateOnlyWhenTheUserAsksAndTheSystemAllows() {
        assertTrue(screen.contains("val animate = animationsEnabled()"))
        assertTrue(screen.contains("AlarmBackdrop(style = style, imageStamp = imageStamp, animate = animate)"))
        val backdrop = File(dir, "AlarmBackdrop.kt").readText()
        assertTrue(backdrop.contains("animate && background.animated"))
        // Frames come from the draw phase, so a moving pattern never recomposes the screen.
        assertTrue(backdrop.contains("clock.longValue"))
        assertTrue(backdrop.contains("PatternMotion.frameStep"))
    }

    @Test
    fun thereIsNoDateOnTheAlarmScreen() {
        val files = dir.listFiles { f -> f.extension == "kt" }.orEmpty().toList() +
                File("src/main/java/app/morning/glory/core/alarmscreen/AlarmScreenStyle.kt") +
                File("src/main/java/app/morning/glory/ui/home/AlarmScreenSettingsView.kt")
        val offenders = files.filter { Regex("""showDate|DateLine|dateLine|alarm_show_date""").containsMatchIn(it.readText()) }.map { it.name }
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun theFlowerPatternsShowTheLogoNotTheOldFlower() {
        val patterns = File(dir, "AlarmPatterns.kt").readText()
        assertTrue(patterns.contains("drawLogo("))
        assertTrue(patterns.contains("drawLogoSilhouette("))
        assertFalse(patterns.contains("drawFlower("))
        assertFalse(patterns.contains("drawFlowerSilhouette("))
        // The logo keeps drifting at the flower's pace, the heart against the wedges.
        assertTrue(patterns.contains("FlowerGeometry.slowRotation(millis)"))
        assertTrue(patterns.contains("FlowerGeometry.innerCounterRotation(millis)"))
    }

    @Test
    fun theIndicatorIsTheLogoInThemeColours() {
        assertTrue(screen.contains("MorningGloryLogo("))
        assertFalse(screen.contains("ic_launcher_foreground"))
    }

    @Test
    fun theOldFrozenClockIsGone() {
        assertFalse("the time must keep moving while the alarm rings", screen.contains("SimpleDateFormat"))
    }
}
