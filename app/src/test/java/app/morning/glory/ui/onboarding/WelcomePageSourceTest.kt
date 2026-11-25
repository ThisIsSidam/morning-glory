package app.morning.glory.ui.onboarding

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guards (a JVM test cannot render Compose) for the welcome page: the large, slowly
 * drifting logo replaced the clock and the old flower, there is no small icon beside it, and the page
 * honours "animations off".
 */
class WelcomePageSourceTest {

    private val dir = File("src/main/java/app/morning/glory/ui/onboarding")
    private val page get() = File(dir, "WelcomePage.kt").readText()
    private val logo get() = File(dir, "WelcomeLogo.kt").readText()

    @Test
    fun welcomePage_hasNoBloomNoClockNoSmallIconAndNoWhiteTile() {
        assertFalse(page.contains("MorningGloryBloom"))
        assertFalse("the clock was replaced by the logo", page.contains("WelcomeClock"))
        assertFalse("the old flower was replaced by the logo", page.contains("WelcomeFlower"))
        assertFalse("the large logo is the only mark on the page", page.contains("MorningGloryLogo("))
        assertFalse(page.contains("AppIconBadge"))
        assertFalse(page.contains("ic_launcher_foreground"))
    }

    @Test
    fun welcomePage_showsTheLargeLogo() {
        assertTrue(page.contains("WelcomeLogo("))
        assertTrue(page.contains("logoPlacement("))
    }

    @Test
    fun welcomePage_respectsAnimationsOff() {
        assertTrue("the page must ask whether animations are on", page.contains("animationsEnabled()"))
        val shared = File("src/main/java/app/morning/glory/shared/components/AnimationsEnabled.kt").readText()
        assertTrue(shared.contains("ANIMATOR_DURATION_SCALE"))
    }

    @Test
    fun welcomeLogo_driftsEveryFrameOnlyWhenAnimated() {
        assertTrue(logo.contains("withFrameNanos"))
        assertTrue("the drift loop must be guarded by the animate flag", logo.contains("if (animate)"))
        assertTrue(logo.contains("FlowerGeometry.slowRotation"))
        assertTrue("the heart turns against the wedges", logo.contains("FlowerGeometry.innerCounterRotation"))
        assertTrue(logo.contains("FlowerGeometry.REST_ROTATION"))
        assertTrue(logo.contains("drawLogo("))
    }

    @Test
    fun welcomeLogo_usesThemeColoursOnly() {
        assertTrue(logo.contains("MaterialTheme.colorScheme"))
    }

    @Test
    fun oldClockBloomAndFlowerFilesAreGone() {
        assertFalse(File(dir, "BloomGeometry.kt").exists())
        assertFalse(File(dir, "WelcomeClock.kt").exists())
        assertFalse(File(dir, "ClockGeometry.kt").exists())
        assertFalse(File(dir, "WelcomeFlower.kt").exists())
        assertFalse(File(dir, "FlowerPlacement.kt").exists())
        assertFalse(File("src/main/java/app/morning/glory/shared/flower/FlowerArt.kt").readText().contains("fun DrawScope.drawFlower"))
    }
}
