package app.morning.glory.ui.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlowerPlacementTest {

    private val eps = 0.001f

    @Test
    fun onATypicalPhone() {
        val p = flowerPlacement(360f, 800f)
        assertEquals(187.2f, p.radius, eps)
        assertEquals(313.2f, p.centerX, eps)
        assertEquals(240f, p.centerY, eps)
    }

    @Test
    fun staysAboveTheTextClearOfTheLogoAndCutByTheRightEdge() {
        val logoRight = 8f + 78f
        val sizes = listOf(360f to 800f, 320f to 480f, 800f to 360f, 1280f to 800f, 200f to 200f)
        for ((width, height) in sizes) {
            val p = flowerPlacement(width, height)
            assertTrue("$width x $height: flower reaches too far down", p.centerY + p.radius <= 0.56f * height)
            assertTrue("$width x $height: flower is not cut by the right edge", p.centerX > width - p.radius)
            assertTrue("$width x $height: flower overlaps the logo", p.centerX - p.radius >= logoRight)
        }
    }

    @Test
    fun isBigEnoughToBeTheHeroOfThePage() {
        assertTrue(flowerPlacement(360f, 800f).radius > 170f)
    }

    @Test
    fun radiusIsCappedByTheHeightOnWideScreens() {
        val p = flowerPlacement(1280f, 800f)
        assertEquals(200f, p.radius, eps)
    }
}
