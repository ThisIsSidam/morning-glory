package app.morning.glory.ui.qr_scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanFrameTest {

    @Test
    fun portraitPhone() =
        assertEquals(ScanFrame(left = 140, top = 408, size = 799), scanFrameFor(1080, 2400))

    @Test
    fun shortScreenIsLimitedByHeight() {
        val frame = scanFrameFor(1080, 1200)
        assertEquals(ScanFrame(300, 204, 480), frame)
        assertEquals(684, frame.bottom)
    }

    @Test
    fun alwaysInsideContainer() {
        listOf(1080 to 2400, 1080 to 1200, 720 to 1280, 2000 to 900).forEach { (w, h) ->
            val frame = scanFrameFor(w, h)
            assertTrue("left in $w x $h", frame.left >= 0)
            assertTrue("top in $w x $h", frame.top >= 0)
            assertTrue("right in $w x $h", frame.right <= w)
            assertTrue("bottom in $w x $h", frame.bottom <= h)
        }
    }

    @Test
    fun isSquareAndCentredHorizontally() {
        val frame = scanFrameFor(1080, 2400)
        assertEquals(frame.right.toFloat(), (1080 - frame.left).toFloat(), 1f)
        assertEquals(frame.size, frame.right - frame.left)
        assertEquals(frame.size, frame.bottom - frame.top)
    }

    @Test
    fun zeroContainerGivesEmptyFrame() =
        assertEquals(ScanFrame(0, 0, 0), scanFrameFor(0, 0))
}
