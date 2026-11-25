package app.morning.glory.ui.home

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Source-level guards for the Alarm screen settings page (a JVM test cannot drive Compose touches). */
class AlarmScreenSettingsViewSourceTest {

    private val source = File("src/main/java/app/morning/glory/ui/home/AlarmScreenSettingsView.kt").readText()

    @Test
    fun previewsDoNotConsumeTouches() {
        // Consuming events in the preview made swatches untappable and stopped the page scrolling
        // when a drag began over one. A transparent layer blocks the buttons without consuming.
        assertFalse(source.contains("PointerEventPass"))
        assertFalse(source.contains(".consume()"))
        assertTrue(source.contains("matchParentSize().pointerInput(Unit) {}"))
    }

    @Test
    fun everyChoiceIsSavedStraightAway() {
        assertTrue(source.contains("AppPreferences.alarmScreenStyle = new"))
        // The only place the preference is written is the one update() helper.
        assertEquals(1, Regex("""AppPreferences\.alarmScreenStyle\s*=""").findAll(source).count())
    }

    @Test
    fun aFailedImportKeepsThePreviousChoice() {
        val branch = source.substringAfter("AlarmImageStore.import(context, uri)")
        assertTrue(branch.contains("else"))
        assertTrue(branch.contains("could not be used"))
    }

    @Test
    fun swatchesStayStillAndTheLivePreviewMoves() {
        // Small swatches never animate (they are a list of choices); the live preview is the real
        // AlarmScreen, which animates when the pattern is set to and the system allows it.
        assertTrue(source.contains("AlarmBackdrop(style = swatchStyle(item))"))
        assertFalse(Regex("""AlarmBackdrop\([^)]*animate\s*=\s*true""").containsMatchIn(source))
    }

    @Test
    fun patternsHaveAnAnimateSwitchThatKeepsThePreset() {
        assertTrue(source.contains("Animate the pattern"))
        assertTrue(source.contains("background.copy(animated = it)"))
        assertTrue(source.contains("background.copy(preset = it)"))
    }

    @Test
    fun previewOpensTheAlarmScreenSilently() {
        assertTrue(source.contains("AlarmActivity.PREVIEW_EXTRA_KEY"))
    }
}
