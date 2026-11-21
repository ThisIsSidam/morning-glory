package app.morning.glory.core.onboarding

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionOutcomeTest {

    @Test
    fun granted_neverNeedsSettings() =
        assertFalse(PermissionOutcome.needsSettings(granted = true, rationaleBefore = false, rationaleAfter = false))

    @Test
    fun firstDenial_systemDialogWasShown_noSettings() =
        // Before the first request the rationale flag is false; after one denial it becomes true.
        assertFalse(PermissionOutcome.needsSettings(granted = false, rationaleBefore = false, rationaleAfter = true))

    @Test
    fun secondDenial_userJustRefusedInTheDialog_noSettings() =
        // The user chose "Don't allow" a second time; do not push them to Settings right after.
        assertFalse(PermissionOutcome.needsSettings(granted = false, rationaleBefore = true, rationaleAfter = false))

    @Test
    fun alreadyPermanentlyDenied_noDialogAppeared_needsSettings() =
        // No dialog can be shown, so the answer came back at once with the flag still false.
        assertTrue(PermissionOutcome.needsSettings(granted = false, rationaleBefore = false, rationaleAfter = false))
}
