package app.morning.glory.ui.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlideToStopTest {

    private val eps = 0.0001f

    @Test
    fun progress_isZeroAtRestAndOneAtTheFarEnd() {
        assertEquals(0f, slideProgress(0f, 300f, 56f), eps)
        assertEquals(1f, slideProgress(244f, 300f, 56f), eps)
    }

    @Test
    fun progress_isProportionalAlongTheTravel() {
        assertEquals(0.5f, slideProgress(122f, 300f, 56f), eps)
        assertEquals(0.25f, slideProgress(61f, 300f, 56f), eps)
    }

    @Test
    fun progress_isClampedOutsideTheTrack() {
        assertEquals(0f, slideProgress(-40f, 300f, 56f), eps)
        assertEquals(1f, slideProgress(900f, 300f, 56f), eps)
    }

    @Test
    fun progress_isZeroWhenThereIsNoRoomToSlide() {
        assertEquals(0f, slideProgress(50f, 0f, 56f), eps)
        assertEquals(0f, slideProgress(50f, 56f, 56f), eps)
        assertEquals(0f, slideProgress(50f, 40f, 56f), eps)
        assertEquals(0f, slideProgress(50f, -10f, 56f), eps)
    }

    @Test
    fun shortDragsAreNotComplete() {
        assertFalse(isSlideComplete(0f))
        assertFalse(isSlideComplete(0.1f))
        assertFalse(isSlideComplete(0.4f))
        assertFalse(isSlideComplete(0.84f))
    }

    @Test
    fun almostAllTheWayIsComplete() {
        assertTrue(isSlideComplete(0.85f))
        assertTrue(isSlideComplete(0.9f))
        assertTrue(isSlideComplete(1f))
    }

    @Test
    fun aTapNeverCompletes() {
        // A tap is a zero-length drag: no offset at all.
        assertFalse(isSlideComplete(slideProgress(0f, 300f, 56f)))
    }

    @Test
    fun aNarrowTrackNeverCompletesByAccident() {
        assertFalse(isSlideComplete(slideProgress(10f, 40f, 56f)))
    }
}
