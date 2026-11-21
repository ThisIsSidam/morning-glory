package app.morning.glory.shared.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.morning.glory.core.extensions.toast

/**
 * Evaluates [check] now and again every time the screen resumes, so a status changed in the
 * system settings is picked up when the user comes back.
 */
@Composable
fun rememberResumedCheck(check: () -> Boolean): State<Boolean> {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentCheck by rememberUpdatedState(check)
    val state = remember { mutableStateOf(check()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state.value = currentCheck()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return state
}

/**
 * A settings row that shows whether a permission-like access is granted. Tapping it when it is
 * not granted calls [onRequest]; when it is, a toast says there is nothing to do.
 */
@Composable
fun PermissionStatusRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    position: GroupPosition,
    granted: Boolean,
    onRequest: () -> Unit,
    grantedLabel: String = "Allowed"
) {
    val context = LocalContext.current

    SettingsRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        position = position,
        onClick = {
            if (granted) context.toast("No Action Needed") else onRequest()
        },
        trailing = {
            SettingsValueTrailing(
                value = if (granted) grantedLabel else "Allow",
                dropdown = false
            )
        }
    )
}
