package app.morning.glory.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import java.io.File
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The app's own scheme, used unless Material You colours are on. It is generated from one blue and
 * must stay readable.
 */
class FallbackSchemeTest {

    private fun channel(c: Float): Double =
        if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun pairs(s: ColorScheme): List<Triple<String, Color, Color>> = listOf(
        Triple("primary", s.primary, s.onPrimary),
        Triple("primaryContainer", s.primaryContainer, s.onPrimaryContainer),
        Triple("secondary", s.secondary, s.onSecondary),
        Triple("secondaryContainer", s.secondaryContainer, s.onSecondaryContainer),
        Triple("tertiary", s.tertiary, s.onTertiary),
        Triple("tertiaryContainer", s.tertiaryContainer, s.onTertiaryContainer),
        Triple("error", s.error, s.onError),
        Triple("errorContainer", s.errorContainer, s.onErrorContainer),
        Triple("background", s.background, s.onBackground),
        Triple("surface", s.surface, s.onSurface),
        Triple("surfaceVariant", s.surfaceVariant, s.onSurfaceVariant),
        Triple("surfaceContainer", s.surfaceContainer, s.onSurface),
        Triple("surfaceContainerHigh", s.surfaceContainerHigh, s.onSurface),
        Triple("inverseSurface", s.inverseSurface, s.inverseOnSurface)
    )

    @Test
    fun darkSchemeIsReadable() {
        for ((name, background, text) in pairs(brandColorScheme(darkTheme = true))) {
            assertTrue("dark $name contrast ${contrast(background, text)}", contrast(background, text) >= 4.5)
        }
    }

    @Test
    fun lightSchemeIsReadable() {
        for ((name, background, text) in pairs(brandColorScheme(darkTheme = false))) {
            assertTrue("light $name contrast ${contrast(background, text)}", contrast(background, text) >= 4.5)
        }
    }

    @Test
    fun theSeedIsTheBlueTheUserChose() {
        assertEquals(0xFF1E66F5, BrandBlue.toArgbLong())
    }

    @Test
    fun theBluePrimaryStaysBlueInDarkAndLight() {
        for (dark in listOf(true, false)) {
            val p = brandColorScheme(dark).primary
            assertTrue("dark=$dark primary must be blue", p.blue > p.red && p.blue > p.green)
        }
    }

    @Test
    fun surfacesAreDarkInDarkAndLightInLight() {
        assertTrue(luminance(brandColorScheme(true).surface) < 0.02)
        assertTrue(luminance(brandColorScheme(false).surface) > 0.9)
    }

    @Test
    fun noStockPurpleOrPinkIsLeft() {
        val source = File("src/main/java/app/morning/glory/ui/theme").listFiles { f -> f.extension == "kt" }.orEmpty()
            .joinToString("\n") { it.readText() }
        assertFalse(source.contains("Purple"))
        assertFalse(source.contains("Pink"))
    }

    @Test
    fun themeUsesTheBrandSchemeUnlessMaterialYouIsOn() {
        val theme = File("src/main/java/app/morning/glory/ui/theme/Theme.kt").readText()
        assertTrue(theme.contains("brandColorScheme(darkTheme)"))
        assertFalse(theme.contains("Flower"))
    }

    private fun Color.toArgbLong(): Long {
        val a = (alpha * 255f + 0.5f).toLong()
        val r = (red * 255f + 0.5f).toLong()
        val g = (green * 255f + 0.5f).toLong()
        val b = (blue * 255f + 0.5f).toLong()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
