package app.morning.glory.ui.alarm

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Source-level guards (a JVM test cannot render Compose) for the Steps alarm route and the Measure route. */
class StepsRouteSourceTest {

    private val alarmDir = File("src/main/java/app/morning/glory/ui/alarm")
    private val route = File(alarmDir, "StepsRoute.kt").readText()
    private val endless = File(alarmDir, "EndlessRoute.kt").readText()
    private val panel = File(alarmDir, "StepsPanel.kt").readText()
    private val motes = File(alarmDir, "AlarmMotes.kt").readText()
    private val screen = File(alarmDir, "AlarmScreen.kt").readText()
    private val sheet = File("src/main/java/app/morning/glory/ui/home/components/sheets/MeasureStepsSheet.kt").readText()
    private val splash = File("src/main/java/app/morning/glory/ui/splash/MorningGlorySplash.kt").readText()

    @Test
    fun theFootprintTrailIsGone() {
        assertFalse(File(alarmDir, "StepTrail.kt").exists())
        assertFalse(File(alarmDir, "StepTrailGeometry.kt").exists())
        for (source in listOf(panel, sheet, screen)) {
            assertFalse(source.contains("StepTrail"))
            assertFalse(source.contains("TrailState"))
        }
    }

    @Test
    fun theAlarmNeverShowsTheStepCount() {
        // The goal is written once, on the route; the steps walked only move the dot.
        assertTrue(route.contains("\"${'$'}goal steps\""))
        assertFalse(route.contains("\"${'$'}steps"))
        assertFalse(panel.contains("Text(text = \"${'$'}steps"))
        assertFalse(panel.contains("of ${'$'}goal"))
        assertFalse(sheet.contains("text = \"${'$'}steps\""))
    }

    @Test
    fun theAlarmLineChangesWithAnimationAndIsAnnouncedToAScreenReader() {
        assertTrue(panel.contains("AnimatedContent("))
        assertTrue(panel.contains("lineTransition(animate)"))
        assertTrue(panel.contains("StepsMessages.alarm("))
        assertTrue(panel.contains("LiveRegionMode.Polite"))
    }

    @Test
    fun theMeasureSheetAnimatesItsHintItsButtonLabelAndItsButtonColour() {
        assertTrue(sheet.contains("AnimatedContent("))
        assertTrue(sheet.contains("StepsMessages.measure(steps)"))
        assertTrue(sheet.contains("StepsMessages.measureButton("))
        assertTrue(sheet.contains("animateColorAsState("))
        assertTrue(sheet.contains("EndlessRoute("))
        // The easter eggs read as such: italic, in the accent colour.
        assertTrue(sheet.contains("FontStyle.Italic"))
        assertTrue(sheet.contains("colors.tertiary"))
    }

    @Test
    fun withAnimationsOffTextIsSwappedAndNothingMoves() {
        assertTrue(panel.contains("EnterTransition.None togetherWith ExitTransition.None"))
        assertTrue(route.contains("if (animate) progress.animateTo(") && route.contains("progress.snapTo(target)"))
        assertTrue(endless.contains("walked.snapTo("))
        assertTrue(route.contains("if (!animate) return@LaunchedEffect"))
        assertTrue(endless.contains("if (!animate || !waiting) return@LaunchedEffect"))
    }

    @Test
    fun theFlowerAtTheEndIsTheLogoBloomingNotADrawingOfItsOwn() {
        assertTrue(route.contains("drawBloomingLogo("))
        assertTrue(route.contains("StepsRouteGeometry.bloomMillis(p)"))
        assertTrue(splash.contains("drawBloomingLogo("))
        assertFalse(splash.contains("private fun wedgePath"))
    }

    @Test
    fun framesComeFromTheDrawPhaseSoAMovingRouteNeverRecomposesTheScreen() {
        assertTrue(route.contains("clock.longValue"))
        assertTrue(route.contains("withFrameNanos"))
        assertTrue(endless.contains("clock.longValue"))
        assertTrue(motes.contains("clock.longValue"))
    }

    @Test
    fun aStepPlaysAnEffectButOnlyForStepsTakenWhileShown() {
        assertTrue(route.contains("var seenSteps by remember { mutableIntStateOf(steps) }"))
        assertTrue(route.contains("steps > seenSteps"))
    }

    @Test
    fun theMotesOnlyDriftOnTheStepsAlarmWhenAnimationsAreOn() {
        assertTrue(screen.contains("if (animate && effectiveLock is AlarmLock.Steps) AlarmMotes()"))
    }

    @Test
    fun theRoutesDeclareNoColours() {
        val literal = Regex("""Color\(\s*0x|Color\.(White|Black|Red|Green|Blue|Gray|Yellow|Cyan|Magenta)\b|colorResource|R\.color\.""")
        for ((name, source) in listOf("StepsRoute" to route, "EndlessRoute" to endless, "AlarmMotes" to motes, "StepsPanel" to panel)) {
            assertFalse("$name must take colours from MaterialTheme.colorScheme", literal.containsMatchIn(source))
        }
    }
}
