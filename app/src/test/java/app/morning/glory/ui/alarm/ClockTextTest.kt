package app.morning.glory.ui.alarm

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockTextTest {

    @Test
    fun digitalText_isTwentyFourHourWithLeadingZeros() {
        assertEquals("06:30", digitalText(LocalTime.of(6, 30)))
        assertEquals("00:00", digitalText(LocalTime.of(0, 0)))
        assertEquals("23:59", digitalText(LocalTime.of(23, 59, 59)))
        assertEquals("09:05", digitalText(LocalTime.of(9, 5)))
    }
}
