package app.morning.glory.ui.home

/** The full-screen places reachable from the home screen. Only [HOME] sits at the bottom of the stack. */
enum class HomeDestination {
    HOME,
    NIGHT_CLOCK,
    SETTINGS;

    /** Where system Back goes from here, or null when it should leave the app. */
    fun backTarget(): HomeDestination? = if (this == HOME) null else HOME
}
