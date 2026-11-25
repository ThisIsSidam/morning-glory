package app.morning.glory.core.alarmscreen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmScreenStyleTest {

    private val default = AlarmScreenStyle.DEFAULT

    @Test
    fun defaultKeepsTodaysLook() {
        assertEquals(AlarmBackground.Gradient(GradientPreset.THEME), default.background)
        assertEquals(0, default.blurPercent)
        assertEquals(ClockStyle.DIGITAL, default.clock)
        assertEquals(ControlsStyle.PILLS, default.controls)
    }

    @Test
    fun patternsStandStillUnlessAsked() {
        assertFalse(AlarmBackground.Pattern(PatternPreset.FLOWER).animated)
        assertFalse((AlarmBackground.parse("pattern:waves") as AlarmBackground.Pattern).animated)
    }

    @Test
    fun everyBackgroundKeyRoundTrips() {
        val all = GradientPreset.entries.map { AlarmBackground.Gradient(it) } +
                PatternPreset.entries.map { AlarmBackground.Pattern(it) } +
                PatternPreset.entries.map { AlarmBackground.Pattern(it, animated = true) } +
                AlarmBackground.Image
        for (background in all) {
            assertEquals(background, AlarmBackground.parse(background.key))
        }
    }

    @Test
    fun backgroundKeysAreStable() {
        assertEquals("gradient:theme", AlarmBackground.Gradient(GradientPreset.THEME).key)
        assertEquals("pattern:flower", AlarmBackground.Pattern(PatternPreset.FLOWER).key)
        // A pattern saved before animation existed stays a still one.
        assertEquals("pattern:flower:animated", AlarmBackground.Pattern(PatternPreset.FLOWER, animated = true).key)
        assertEquals("pattern:bloom_field:animated", AlarmBackground.Pattern(PatternPreset.BLOOM_FIELD, animated = true).key)
        assertEquals("image", AlarmBackground.Image.key)
    }

    @Test
    fun unknownBackgroundsFallBackToTheDefault() {
        val fallback = default.background
        for (raw in listOf(null, "", " ", "gradient:", "gradient:nope", "pattern:nope", "gradient:flower", "pattern:theme", "photo", "image:1", "GRADIENT:THEME",
            "pattern:flower:", "pattern:flower:spin", "pattern:flower:ANIMATED", "pattern:flower:animated:x", "gradient:theme:animated", "image:animated")) {
            assertEquals("'$raw'", fallback, AlarmBackground.parse(raw))
        }
    }

    @Test
    fun allKeysAreUnique() {
        val keys = GradientPreset.entries.map { AlarmBackground.Gradient(it).key } +
                PatternPreset.entries.map { AlarmBackground.Pattern(it).key } +
                PatternPreset.entries.map { AlarmBackground.Pattern(it, animated = true).key } +
                AlarmBackground.Image.key
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(ClockStyle.entries.size, ClockStyle.entries.map { it.key }.toSet().size)
        assertEquals(ControlsStyle.entries.size, ControlsStyle.entries.map { it.key }.toSet().size)
    }

    @Test
    fun fromStoredReadsEveryField() {
        val style = AlarmScreenStyle.fromStored(
            background = "pattern:waves:animated", blurPercent = 40, clock = "analog", controls = "slide"
        )
        assertEquals(AlarmBackground.Pattern(PatternPreset.WAVES, animated = true), style.background)
        assertEquals(40, style.blurPercent)
        assertEquals(ClockStyle.ANALOG, style.clock)
        assertEquals(ControlsStyle.SLIDE, style.controls)
    }

    @Test
    fun fromStoredWithNothingStoredIsTheDefault() =
        assertEquals(default, AlarmScreenStyle.fromStored(null, 0, null, null))

    @Test
    fun fromStoredIgnoresUnknownClockAndControls() {
        val style = AlarmScreenStyle.fromStored("gradient:dusk", 0, "roman", "swipe-up")
        assertEquals(ClockStyle.DIGITAL, style.clock)
        assertEquals(ControlsStyle.PILLS, style.controls)
        assertEquals(AlarmBackground.Gradient(GradientPreset.DUSK), style.background)
    }

    @Test
    fun blurIsClampedToZeroToOneHundred() {
        assertEquals(0, AlarmScreenStyle.fromStored(null, -5, null, null).blurPercent)
        assertEquals(100, AlarmScreenStyle.fromStored(null, 250, null, null).blurPercent)
        assertEquals(37, AlarmScreenStyle.fromStored(null, 37, null, null).blurPercent)
    }

    @Test
    fun everyGradientHasTwoStopsAndEndsInTheSurface() {
        for (preset in GradientPreset.entries) {
            assertTrue("${preset.key} needs two stops", preset.stops.size >= 2)
            assertEquals("${preset.key} must end dark so the buttons stay readable", ThemeColor.SURFACE, preset.stops.last())
            assertTrue(preset.label.isNotBlank())
        }
    }

    @Test
    fun themeGradientIsTodaysLook() {
        assertEquals(listOf(ThemeColor.PRIMARY, ThemeColor.SURFACE), GradientPreset.THEME.stops)
        assertEquals(GradientDirection.DIAGONAL, GradientPreset.THEME.direction)
        assertEquals(GradientPreset.THEME, GradientPreset.entries.first())
    }

    @Test
    fun gradientLinesRunAcrossTheScreen() {
        assertEquals(GradientLine(0f, 0f, 400f, 800f), gradientLine(GradientDirection.DIAGONAL, 400f, 800f))
        assertEquals(GradientLine(400f, 0f, 0f, 800f), gradientLine(GradientDirection.ANTI_DIAGONAL, 400f, 800f))
        assertEquals(GradientLine(0f, 0f, 0f, 800f), gradientLine(GradientDirection.VERTICAL, 400f, 800f))
    }

    @Test
    fun everyPresetHasALabel() {
        assertTrue(PatternPreset.entries.all { it.label.isNotBlank() })
        assertTrue(ClockStyle.entries.all { it.label.isNotBlank() })
        assertTrue(ControlsStyle.entries.all { it.label.isNotBlank() })
    }
}
