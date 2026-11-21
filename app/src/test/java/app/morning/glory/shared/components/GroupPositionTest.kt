package app.morning.glory.shared.components

import org.junit.Assert.assertEquals
import org.junit.Test

class GroupPositionTest {

    @Test
    fun groupPosition_single() =
        assertEquals(GroupPosition.SINGLE, groupPosition(0, 1))

    @Test
    fun groupPosition_two() {
        assertEquals(GroupPosition.FIRST, groupPosition(0, 2))
        assertEquals(GroupPosition.LAST, groupPosition(1, 2))
    }

    @Test
    fun groupPosition_three() {
        assertEquals(GroupPosition.FIRST, groupPosition(0, 3))
        assertEquals(GroupPosition.MIDDLE, groupPosition(1, 3))
        assertEquals(GroupPosition.LAST, groupPosition(2, 3))
    }
}
