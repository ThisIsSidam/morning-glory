package app.morning.glory.core.onboarding

object PermissionOutcome {
    /**
     * True when a runtime-permission request came back denied without the system having shown a
     * dialog, because the permission was already permanently denied. The only way to allow it is
     * then the app's settings page.
     *
     * `shouldShowRequestPermissionRationale` is false before the very first request, true after a
     * first denial, and false again once denial is permanent. So "false before, false after and
     * denied" is the no-dialog case; a first denial (false -> true) and a second, explicit denial
     * (true -> false) both mean the user just answered a dialog and must not be sent to Settings.
     */
    fun needsSettings(granted: Boolean, rationaleBefore: Boolean, rationaleAfter: Boolean): Boolean =
        !granted && !rationaleBefore && !rationaleAfter
}
