package app.morning.glory.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The check that decides whether the system's colour roles can be used or Compose's scheme is kept. */
class SystemColorSchemeTest {

    @Test
    fun contrastRatioSpansOneToTwentyOne() {
        assertEquals(21f, contrastRatio(Color.Black, Color.White), 0.01f)
        assertEquals(1f, contrastRatio(Color.Red, Color.Red), 0.001f)
    }

    @Test
    fun theBrandSchemesAreReadable() {
        assertTrue(brandColorScheme(darkTheme = true).isReadable())
        assertTrue(brandColorScheme(darkTheme = false).isReadable())
    }

    @Test
    fun aSchemeWithTextTheSameShadeAsItsSurfaceIsNotReadable() {
        assertFalse(brandColorScheme(true).let { it.copy(onSurface = it.surface) }.isReadable())
        assertFalse(brandColorScheme(false).let { it.copy(onPrimaryContainer = it.primaryContainer) }.isReadable())
    }
}
