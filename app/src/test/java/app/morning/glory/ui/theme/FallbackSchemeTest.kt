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
 * The scheme used when Material You colours are not available (Android 8 to 11). It is the flower's
 * blue, generated as a full Material tonal scheme, and must stay readable.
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
        for ((name, background, text) in pairs(FlowerDarkScheme)) {
            assertTrue("dark $name contrast ${contrast(background, text)}", contrast(background, text) >= 4.5)
        }
    }

    @Test
    fun lightSchemeIsReadable() {
        for ((name, background, text) in pairs(FlowerLightScheme)) {
            assertTrue("light $name contrast ${contrast(background, text)}", contrast(background, text) >= 4.5)
        }
    }

    @Test
    fun darkPrimaryIsTheFlowersLightBlue() {
        val p = FlowerDarkScheme.primary
        assertTrue("blue must dominate", p.blue > p.red && p.blue >= p.green)
        assertEquals(0xFF94CDF6, p.toArgbLong())
        assertEquals(0xFF004C6D, FlowerDarkScheme.primaryContainer.toArgbLong())
    }

    @Test
    fun lightPrimaryIsADeepBlue() {
        val p = FlowerLightScheme.primary
        assertTrue(p.blue > p.red && p.blue > p.green)
        assertEquals(0xFF246488, p.toArgbLong())
    }

    @Test
    fun surfacesAreDarkInDarkAndLightInLight() {
        assertTrue(luminance(FlowerDarkScheme.surface) < 0.02)
        assertTrue(luminance(FlowerLightScheme.surface) > 0.9)
    }

    @Test
    fun noStockPurpleOrPinkIsLeft() {
        val source = File("src/main/java/app/morning/glory/ui/theme").listFiles { f -> f.extension == "kt" }.orEmpty()
            .joinToString("\n") { it.readText() }
        assertFalse(source.contains("Purple"))
        assertFalse(source.contains("Pink"))
    }

    @Test
    fun themeFallsBackToTheFlowerSchemes() {
        val theme = File("src/main/java/app/morning/glory/ui/theme/Theme.kt").readText()
        assertTrue(theme.contains("FlowerDarkScheme"))
        assertTrue(theme.contains("FlowerLightScheme"))
    }

    private fun Color.toArgbLong(): Long {
        val a = (alpha * 255f + 0.5f).toLong()
        val r = (red * 255f + 0.5f).toLong()
        val g = (green * 255f + 0.5f).toLong()
        val b = (blue * 255f + 0.5f).toLong()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
