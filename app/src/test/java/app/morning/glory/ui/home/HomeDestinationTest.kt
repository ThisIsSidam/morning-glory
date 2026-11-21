package app.morning.glory.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeDestinationTest {

    @Test
    fun backFromSettings_returnsToHome() =
        assertEquals(HomeDestination.HOME, HomeDestination.SETTINGS.backTarget())

    @Test
    fun backFromNightClock_returnsToHome() =
        assertEquals(HomeDestination.HOME, HomeDestination.NIGHT_CLOCK.backTarget())

    @Test
    fun backFromHome_leavesTheApp() =
        assertNull(HomeDestination.HOME.backTarget())
}
