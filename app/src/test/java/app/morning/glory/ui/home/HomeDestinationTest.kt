package app.morning.glory.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeDestinationTest {

    @Test
    fun backFromSettings_returnsToHome() =
        assertEquals(HomeDestination.HOME, HomeDestination.SETTINGS.backTarget())

    @Test
    fun backFromNightClock_returnsToHome() =
        assertEquals(HomeDestination.HOME, HomeDestination.NIGHT_CLOCK.backTarget())

    @Test
    fun backFromAlarmScreenSettings_returnsToSettings() =
        assertEquals(HomeDestination.SETTINGS, HomeDestination.ALARM_SCREEN.backTarget())

    @Test
    fun backFromDismissLock_returnsToSettings() =
        assertEquals(HomeDestination.SETTINGS, HomeDestination.DISMISS_LOCK.backTarget())

    @Test
    fun backFromHome_leavesTheApp() =
        assertNull(HomeDestination.HOME.backTarget())

    @Test
    fun everyDestinationEventuallyBacksOutToHome() {
        for (start in HomeDestination.entries) {
            var current: HomeDestination? = start
            var steps = 0
            while (current != null && current != HomeDestination.HOME) {
                current = current.backTarget()
                assertTrue("$start never reaches home", ++steps < 10)
            }
        }
    }
}
