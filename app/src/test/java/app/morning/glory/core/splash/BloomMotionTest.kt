package app.morning.glory.core.splash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BloomMotionTest {

    private val end = BloomMotion.DURATION_MILLIS.toFloat()

    @Test
    fun nothingShowsAtTheStart() {
        for (k in 0 until 6) {
            val wedge = BloomMotion.wedge(k, 0f)
            assertEquals(0f, wedge.alpha, 0f)
            assertEquals(0f, wedge.scale, 0f)
        }
        assertEquals(0f, BloomMotion.heart(0f).alpha, 0f)
    }

    @Test
    fun endsInTheLogosRestingPose() {
        for (k in 0 until 6) {
            val wedge = BloomMotion.wedge(k, end)
            assertEquals(60f * k, wedge.degrees, 0.001f)
            assertEquals(1f, wedge.scale, 0.001f)
            assertEquals(1f, wedge.alpha, 0f)
        }
        val heart = BloomMotion.heart(end)
        assertEquals(1f, heart.alpha, 0.001f)
        assertEquals(1f, heart.scale, 0.001f)
        assertEquals(0f, heart.degrees, 0.001f)
    }

    @Test
    fun wedgesComeOneAfterAnother() {
        val moment = 300f
        val alphas = (0 until 6).map { BloomMotion.wedge(it, moment).alpha }
        assertTrue("each wedge starts after the one before it: $alphas", alphas.zipWithNext().all { (a, b) -> a >= b })
        assertTrue(alphas.first() > alphas.last())
    }

    @Test
    fun theHeartOpensAfterTheWedges() {
        assertEquals(0f, BloomMotion.heart(700f).alpha, 0f)
        assertTrue(BloomMotion.wedge(5, 700f).alpha > 0f)
    }

    @Test
    fun theLastWedgeIsInPlaceBeforeTheAnimationEnds() {
        val lastDone = 100f + 85f * 5 + 560f
        assertTrue(lastDone <= end)
        assertEquals(1f, BloomMotion.wedge(5, lastDone).scale, 0.001f)
    }
}
