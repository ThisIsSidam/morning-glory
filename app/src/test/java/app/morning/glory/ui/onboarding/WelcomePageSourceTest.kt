package app.morning.glory.ui.onboarding

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guards (a JVM test cannot render Compose) for the welcome page: the clock and the
 * bare logo replaced the flower, the page honours "animations off", and the hands follow the real time.
 */
class WelcomePageSourceTest {

    private val dir = File("src/main/java/app/morning/glory/ui/onboarding")
    private val page get() = File(dir, "WelcomePage.kt").readText()
    private val clock get() = File(dir, "WelcomeClock.kt").readText()

    @Test
    fun welcomePage_hasNoFlowerAndNoWhiteTile() {
        assertFalse(page.contains("MorningGloryBloom"))
        assertFalse("the logo must be the bare art, not the white AppIconBadge tile", page.contains("AppIconBadge"))
        assertTrue(page.contains("R.mipmap.ic_launcher_foreground"))
    }

    @Test
    fun welcomeClock_respectsAnimationsOff() {
        assertTrue(page.contains("ANIMATOR_DURATION_SCALE"))
    }

    @Test
    fun welcomeClock_readsTheClockEveryFrame() {
        assertTrue(clock.contains("LocalTime.now()"))
        assertTrue(clock.contains("withFrameNanos"))
        assertFalse("hands must show the real time, not a fixed one", clock.contains("LocalTime.of("))
    }

    @Test
    fun bloomGeometry_isGone() {
        assertFalse(File(dir, "BloomGeometry.kt").exists())
    }
}
