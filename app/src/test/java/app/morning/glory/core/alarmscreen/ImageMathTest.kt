package app.morning.glory.core.alarmscreen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageMathTest {

    private val eps = 0.0001f

    @Test
    fun sampleSize_isOneForPicturesThatAlreadyFit() {
        assertEquals(1, ImageMath.sampleSizeFor(1080, 2400, 1920))
        assertEquals(1, ImageMath.sampleSizeFor(1920, 1080, 1920))
        assertEquals(1, ImageMath.sampleSizeFor(200, 100, 1920))
    }

    @Test
    fun sampleSize_halvesUntilTheLongEdgeIsNearTheTarget() {
        assertEquals(2, ImageMath.sampleSizeFor(4000, 3000, 1920))
        assertEquals(2, ImageMath.sampleSizeFor(3840, 2160, 1920))
        assertEquals(4, ImageMath.sampleSizeFor(12000, 9000, 1920))
    }

    @Test
    fun sampleSize_neverDecodesBelowTheTarget() {
        for ((w, h) in listOf(4000 to 3000, 12000 to 9000, 6000 to 8000, 5000 to 5000)) {
            val sample = ImageMath.sampleSizeFor(w, h, 1920)
            assertTrue("$w x $h sample $sample", maxOf(w, h) / sample >= 1920)
            assertTrue("sample must be a power of two", sample and (sample - 1) == 0)
        }
    }

    @Test
    fun sampleSize_survivesNonsense() {
        assertEquals(1, ImageMath.sampleSizeFor(0, 0, 1920))
        assertEquals(1, ImageMath.sampleSizeFor(-5, 100, 1920))
        assertEquals(1, ImageMath.sampleSizeFor(4000, 3000, 0))
    }

    @Test
    fun scaledSize_shrinksTheLongEdgeAndKeepsTheShape() {
        assertEquals(1920 to 1440, ImageMath.scaledSize(4000, 3000, 1920))
        assertEquals(1440 to 1920, ImageMath.scaledSize(3000, 4000, 1920))
    }

    @Test
    fun scaledSize_neverUpscales() {
        assertEquals(1080 to 2400, ImageMath.scaledSize(1080, 2400, 2400))
        assertEquals(200 to 100, ImageMath.scaledSize(200, 100, 1920))
    }

    @Test
    fun scaledSize_neverReturnsAZeroSide() {
        val (w, h) = ImageMath.scaledSize(100000, 3, 1920)
        assertTrue(w >= 1 && h >= 1)
    }

    @Test
    fun exifRotation_mapsTheThreeRotations() {
        assertEquals(90, ImageMath.exifRotationDegrees(6))
        assertEquals(180, ImageMath.exifRotationDegrees(3))
        assertEquals(270, ImageMath.exifRotationDegrees(8))
    }

    @Test
    fun exifRotation_isZeroForNormalUnknownAndMirrored() {
        for (orientation in listOf(0, 1, 2, 4, 5, 7, 99, -1)) {
            assertEquals("orientation $orientation", 0, ImageMath.exifRotationDegrees(orientation))
        }
    }

    @Test
    fun blurRadius_goesFromSharpToTheMaximum() {
        assertEquals(0f, ImageMath.blurRadiusDp(0), eps)
        assertEquals(ImageMath.MAX_BLUR_DP, ImageMath.blurRadiusDp(100), eps)
        assertEquals(ImageMath.MAX_BLUR_DP / 2f, ImageMath.blurRadiusDp(50), eps)
    }

    @Test
    fun blurRadius_isClampedAndMonotonic() {
        assertEquals(0f, ImageMath.blurRadiusDp(-20), eps)
        assertEquals(ImageMath.MAX_BLUR_DP, ImageMath.blurRadiusDp(400), eps)
        var last = -1f
        for (p in 0..100 step 10) {
            val r = ImageMath.blurRadiusDp(p)
            assertTrue(r > last)
            last = r
        }
    }

    @Test
    fun softScale_isOneWhenSharpAndAnSixteenthAtFullBlur() {
        assertEquals(1f, ImageMath.softScale(0), eps)
        assertEquals(0.0625f, ImageMath.softScale(100), eps)
        assertEquals(0.25f, ImageMath.softScale(50), eps)
    }

    @Test
    fun softScale_shrinksAsTheBlurGrowsAndIsClamped() {
        assertEquals(1f, ImageMath.softScale(-10), eps)
        assertEquals(0.0625f, ImageMath.softScale(300), eps)
        var last = 2f
        for (p in 0..100 step 10) {
            val s = ImageMath.softScale(p)
            assertTrue(s < last)
            last = s
        }
    }

    @Test
    fun edgeBleedScale_growsWithTheBlurSoFadedEdgesStayOffScreen() {
        assertEquals(1f, ImageMath.edgeBleedScale(0), eps)
        assertTrue(ImageMath.edgeBleedScale(50) > 1f)
        assertTrue(ImageMath.edgeBleedScale(100) > ImageMath.edgeBleedScale(50))
        assertTrue("never zooms in absurdly far", ImageMath.edgeBleedScale(100) < 1.3f)
    }
}
