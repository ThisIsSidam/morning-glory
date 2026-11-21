package app.morning.glory.shared.components

import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A source-level guard (a JVM test cannot render a drawable): the in-app icon badge must draw the
 * same asset the adaptive launcher icon uses as its foreground, not an unrelated drawable of the
 * same name.
 */
class AppIconBadgeSourceTest {

    @Test
    fun badgeDrawsTheAdaptiveIconsForeground() {
        val adaptive = File("src/main/res/mipmap-anydpi-v26/ic_launcher.xml").readText()
        val match = Regex("""<foreground\s+android:drawable="@(\w+)/(\w+)"""").find(adaptive)
        assertNotNull("adaptive icon has no <foreground>", match)
        val (type, name) = match!!.destructured

        val badge = File("src/main/java/app/morning/glory/shared/components/AppIconBadge.kt").readText()
        assertTrue("AppIconBadge must draw R.$type.$name", badge.contains("R.$type.$name"))
    }
}
