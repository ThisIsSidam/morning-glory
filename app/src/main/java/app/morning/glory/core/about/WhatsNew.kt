package app.morning.glory.core.about

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The key changes shown by Settings → What's new, newest-and-biggest first. They cover everything
 * since the last published release (v1.1.0; v1.2.0 was never published).
 *
 * Change [VERSION] and [changes] together with versionName in app/build.gradle.kts; WhatsNewTest
 * fails when the two drift apart. Keep each detail to one short line.
 */
object WhatsNew {
    /** The release these notes describe. versionName starts with it, so "1.3.0-beta.1" counts. */
    const val VERSION = "1.3.0"

    data class Change(val icon: ImageVector, val title: String, val detail: String)

    val changes: List<Change> = listOf(
        Change(
            icon = Icons.Default.FilterVintage,
            title = "A new look",
            detail = "New logo and icon, a blooming splash screen and a blue theme."
        ),
        Change(
            icon = Icons.AutoMirrored.Filled.DirectionsWalk,
            title = "Walk to dismiss",
            detail = "Stop a sleep alarm by walking a set number of steps."
        ),
        Change(
            icon = Icons.Default.Wallpaper,
            title = "Your own alarm screen",
            detail = "Use a gradient, an animated pattern or your own photo."
        ),
        Change(
            icon = Icons.Default.MusicOff,
            title = "Remove the default ringtone",
            detail = "Swipe it away once you have added another sound."
        ),
    )
}
