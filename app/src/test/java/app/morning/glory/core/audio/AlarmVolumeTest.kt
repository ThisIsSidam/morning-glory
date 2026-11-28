package app.morning.glory.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmVolumeTest {

    @Test
    fun aMutedAlarmIsRaisedToHalf() {
        assertEquals(4, AlarmVolume.boostedVolume(current = 0, max = 7))
        assertEquals(8, AlarmVolume.boostedVolume(current = 0, max = 15))
    }

    @Test
    fun aQuietAlarmIsRaisedToHalf() {
        assertEquals(4, AlarmVolume.boostedVolume(current = 3, max = 7))
    }

    @Test
    fun anAlarmAlreadyAtHalfOrLouderIsLeftAlone() {
        assertNull(AlarmVolume.boostedVolume(current = 4, max = 7))
        assertNull(AlarmVolume.boostedVolume(current = 7, max = 7))
    }

    @Test
    fun aBrokenMaxChangesNothing() {
        assertNull(AlarmVolume.boostedVolume(current = 0, max = 0))
    }

    @Test
    fun theVolumeIsPutBackOnlyIfTheUserDidNotChangeItDuringTheRing() {
        assertTrue(AlarmVolume.shouldRestore(current = 4, boostedTo = 4, original = 0))
        assertFalse(AlarmVolume.shouldRestore(current = 6, boostedTo = 4, original = 0))
        assertFalse(AlarmVolume.shouldRestore(current = 4, boostedTo = 4, original = -1))
    }
}
