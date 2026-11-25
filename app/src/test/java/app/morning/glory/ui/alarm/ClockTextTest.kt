package app.morning.glory.ui.alarm

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockTextTest {

    @Test
    fun digitalText_isTwentyFourHourWithLeadingZeros() {
        assertEquals("06:30", digitalText(LocalTime.of(6, 30)))
        assertEquals("00:00", digitalText(LocalTime.of(0, 0)))
        assertEquals("23:59", digitalText(LocalTime.of(23, 59, 59)))
        assertEquals("09:05", digitalText(LocalTime.of(9, 5)))
    }

    @Test
    fun stackedParts_splitHoursAndMinutes() {
        assertEquals("06" to "30", stackedParts(LocalTime.of(6, 30)))
        assertEquals("09" to "05", stackedParts(LocalTime.of(9, 5)))
        assertEquals("00" to "00", stackedParts(LocalTime.MIDNIGHT))
    }

    @Test
    fun stackedPartsJoinedMakeTheDigitalText() {
        val time = LocalTime.of(17, 42)
        val (h, m) = stackedParts(time)
        assertEquals(digitalText(time), "$h:$m")
    }

    @Test
    fun digitRowHeight_isTheDigitsPlusAThinMargin() {
        val digits = 200f * DIGIT_HEIGHT_EM
        assertTrue(digitRowHeight(200f) > digits)
        assertTrue(digitRowHeight(200f) < digits * 1.2f)
    }

    @Test
    fun digitRowHeight_growsWithTheFontSize() {
        assertTrue(digitRowHeight(300f) > digitRowHeight(200f))
        assertEquals(0f, digitRowHeight(0f), 0.0001f)
    }
}
