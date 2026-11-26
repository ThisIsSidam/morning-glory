package app.morning.glory.shared.components

import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A source-level guard (a JVM test cannot render a drawable): the in-app icon badge must draw the
 * same assets the adaptive launcher icons use, for both launcher entries, not unrelated drawables of
 * the same name.
 */
class AppIconBadgeSourceTest {

    private val badge = File("src/main/java/app/morning/glory/shared/components/AppIconBadge.kt").readText()

    private fun check(adaptiveFile: String) {
        val adaptive = File("src/main/res/mipmap-anydpi-v26/$adaptiveFile").readText()
        val foreground = Regex("""<foreground\s+android:drawable="@(\w+)/(\w+)"""").find(adaptive)
        val background = Regex("""<background\s+android:drawable="@(\w+)/(\w+)"""").find(adaptive)
        assertNotNull("$adaptiveFile has no <foreground>", foreground)
        assertNotNull("$adaptiveFile has no <background>", background)
        for (match in listOf(foreground!!, background!!)) {
            val (type, name) = match.destructured
            assertTrue("AppIconBadge must use R.$type.$name", badge.contains("R.$type.$name"))
        }
    }

    @Test
    fun badgeDrawsTheDefaultIconsLayers() = check("ic_launcher.xml")

    @Test
    fun badgeDrawsTheMaterialIconsLayers() = check("ic_launcher_material.xml")
}
