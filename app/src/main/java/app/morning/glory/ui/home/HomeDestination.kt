package app.morning.glory.ui.home

/** The full-screen places reachable from the home screen. Only [HOME] sits at the bottom of the stack. */
enum class HomeDestination {
    HOME,
    NIGHT_CLOCK,
    SETTINGS,
    /** Settings → Alarm screen: how the ringing alarm looks. */
    ALARM_SCREEN,
    /** Settings → Dismiss lock: what a sleep alarm asks for before it stops. */
    DISMISS_LOCK;

    /** Where system Back goes from here, or null when it should leave the app. */
    fun backTarget(): HomeDestination? = when (this) {
        HOME -> null
        ALARM_SCREEN, DISMISS_LOCK -> SETTINGS
        NIGHT_CLOCK, SETTINGS -> HOME
    }
}
