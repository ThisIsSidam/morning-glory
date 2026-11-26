package app.morning.glory.core.launchericon

import java.io.File
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guards for the launcher entries and the icon's colours (a JVM test cannot load
 * resources or the package manager).
 */
class LauncherIconResourcesTest {

    private val res = File("src/main/res")
    private val manifest = File("src/main/AndroidManifest.xml").readText()

    private fun colors(dir: String): Map<String, String> =
        Regex("""<color name="(\w+)">([^<]+)</color>""")
            .findAll(File(res, "$dir/ic_launcher_colors.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    private fun lum(hex: String): Double {
        val v = hex.removePrefix("#").toLong(16)
        fun c(shift: Int): Double {
            val x = ((v shr shift) and 0xFF) / 255.0
            return if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * c(16) + 0.7152 * c(8) + 0.0722 * c(0)
    }

    private fun contrast(a: String, b: String): Double {
        val (hi, lo) = lum(a).let { x -> lum(b).let { y -> maxOf(x, y) to minOf(x, y) } }
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun exactlyTheTwoAliasesAreLauncherEntries() {
        assertEquals(2, Regex("android.intent.category.LAUNCHER").findAll(manifest).count())
        val activity = Regex("""<activity\s+android:name="\.MainActivity".*?/>""", RegexOption.DOT_MATCHES_ALL)
            .find(manifest)!!.value
        assertTrue("MainActivity must not be a launcher entry itself", !activity.contains("LAUNCHER"))
        for (variant in LauncherIconVariant.entries) {
            val name = variant.className.removePrefix("app.morning.glory")
            assertTrue("manifest lacks alias $name", manifest.contains("<activity-alias\n            android:name=\"$name\""))
        }
    }

    @Test
    fun theFreshInstallEntryChangesOnlyOnAndroid12() {
        val base = File(res, "values/launcher_icon.xml").readText()
        val v31 = File(res, "values-v31/launcher_icon.xml").readText()
        assertTrue(base.contains("""name="launcher_default_enabled">true"""))
        assertTrue(base.contains("""name="launcher_material_enabled">false"""))
        assertTrue(v31.contains("""name="launcher_default_enabled">false"""))
        assertTrue(v31.contains("""name="launcher_material_enabled">true"""))
    }

    @Test
    fun materialColoursComeFromTheSystemPalette() {
        for (dir in listOf("values-v31", "values-night-v31")) {
            val text = File(res, "$dir/ic_launcher_colors.xml").readText()
            assertTrue("$dir must use @android:color/system_accent", text.contains("@android:color/system_accent"))
        }
    }

    @Test
    fun everyColourTheIconUsesIsDefinedForLightAndDark() {
        val names = setOf(
            "ic_launcher_background", "ic_launcher_wedge",
            "ic_launcher_material_background", "ic_launcher_material_wedge"
        )
        assertEquals(names, colors("values").keys)
        assertEquals(names, colors("values-night").keys)
    }

    @Test
    fun theDefaultIconIsReadableInLightAndDark() {
        for (dir in listOf("values", "values-night")) {
            val c = colors(dir)
            val ratio = contrast(c.getValue("ic_launcher_background"), c.getValue("ic_launcher_wedge"))
            assertTrue("$dir icon contrast $ratio", ratio >= 4.5)
        }
    }

    @Test
    fun darkIsActuallyDarkAndLightIsLight() {
        assertTrue(lum(colors("values").getValue("ic_launcher_background")) > 0.8)
        assertTrue(lum(colors("values-night").getValue("ic_launcher_background")) < 0.05)
    }
}
