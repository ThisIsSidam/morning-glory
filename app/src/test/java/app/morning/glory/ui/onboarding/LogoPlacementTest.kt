package app.morning.glory.ui.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoPlacementTest {

    private val eps = 0.001f

    @Test
    fun onATypicalPhone() {
        val p = logoPlacement(360f, 800f)
        assertEquals(187.2f, p.radius, eps)
        assertEquals(313.2f, p.centerX, eps)
        assertEquals(240f, p.centerY, eps)
    }

    @Test
    fun staysAboveTheTextAndIsCutByTheRightEdge() {
        val sizes = listOf(360f to 800f, 320f to 480f, 800f to 360f, 1280f to 800f, 200f to 200f)
        for ((width, height) in sizes) {
            val p = logoPlacement(width, height)
            assertTrue("$width x $height: logo reaches too far down", p.centerY + p.radius <= 0.56f * height)
            assertTrue("$width x $height: logo is not cut by the right edge", p.centerX > width - p.radius)
        }
    }

    @Test
    fun isBigEnoughToBeTheHeroOfThePage() {
        assertTrue(logoPlacement(360f, 800f).radius > 170f)
    }

    @Test
    fun radiusIsCappedByTheHeightOnWideScreens() {
        val p = logoPlacement(1280f, 800f)
        assertEquals(200f, p.radius, eps)
    }
}
