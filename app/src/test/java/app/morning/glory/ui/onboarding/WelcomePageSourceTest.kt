package app.morning.glory.ui.onboarding

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guards (a JVM test cannot render Compose) for the welcome page: the slowly drifting
 * flower replaced the clock, the bare logo stays, and the page honours "animations off".
 */
class WelcomePageSourceTest {

    private val dir = File("src/main/java/app/morning/glory/ui/onboarding")
    private val page get() = File(dir, "WelcomePage.kt").readText()
    private val flower get() = File(dir, "WelcomeFlower.kt").readText()

    @Test
    fun welcomePage_hasNoBloomNoClockAndNoWhiteTile() {
        assertFalse(page.contains("MorningGloryBloom"))
        assertFalse("the clock was replaced by the flower", page.contains("WelcomeClock"))
        assertFalse("the logo must be the bare art, not the white AppIconBadge tile", page.contains("AppIconBadge"))
        assertTrue(page.contains("R.mipmap.ic_launcher_foreground"))
    }

    @Test
    fun welcomePage_showsTheFlower() {
        assertTrue(page.contains("WelcomeFlower("))
        assertTrue(page.contains("flowerPlacement("))
    }

    @Test
    fun welcomePage_respectsAnimationsOff() {
        assertTrue("the page must ask whether animations are on", page.contains("animationsEnabled()"))
        val shared = File("src/main/java/app/morning/glory/shared/components/AnimationsEnabled.kt").readText()
        assertTrue(shared.contains("ANIMATOR_DURATION_SCALE"))
    }

    @Test
    fun welcomeFlower_driftsEveryFrameOnlyWhenAnimated() {
        assertTrue(flower.contains("withFrameNanos"))
        assertTrue("the drift loop must be guarded by the animate flag", flower.contains("if (animate)"))
        assertTrue(flower.contains("FlowerGeometry.slowRotation"))
        assertTrue(flower.contains("FlowerGeometry.REST_ROTATION"))
    }

    @Test
    fun welcomeFlower_usesThemeColoursOnly() {
        assertTrue(flower.contains("MaterialTheme.colorScheme"))
    }

    @Test
    fun oldClockAndBloomFilesAreGone() {
        assertFalse(File(dir, "BloomGeometry.kt").exists())
        assertFalse(File(dir, "WelcomeClock.kt").exists())
        assertFalse(File(dir, "ClockGeometry.kt").exists())
    }
}
