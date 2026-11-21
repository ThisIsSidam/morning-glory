package app.morning.glory.core.extensions

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import app.morning.glory.core.onboarding.PermissionSnapshot
import app.morning.glory.core.onboarding.launchFirst

fun Context.toast(message: String) {
    val toast = Toast.makeText(this, message, Toast.LENGTH_SHORT)
    toast.show()
}

/** The hosting [Activity], looking through any [ContextWrapper]s, or null if there is none. */
fun Context.findActivity(): Activity? {
    var context: Context? = this
    while (context != null) {
        if (context is Activity) return context
        context = (context as? ContextWrapper)?.baseContext
    }
    return null
}

/** Opens [url] in whatever app handles it; says so in a toast if nothing does. */
fun Context.openUrl(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (e: ActivityNotFoundException) {
        toast("No app can open this link")
    }
}


fun Context.isIgnoringBatteryOptimizations(): Boolean {
    val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
    return powerManager.isIgnoringBatteryOptimizations(packageName)
}

/** The system screen/dialog that lets the user exempt this app from battery optimization. */
fun Context.batteryOptimizationIntent(): Intent =
    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = "package:$packageName".toUri()
    }

/** The battery exemption dialog, then the general battery settings if that is not supported. */
fun Context.batteryOptimizationIntents(): List<Intent> = listOf(
    batteryOptimizationIntent(),
    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
)

fun Context.requestIgnoreBatteryOptimizations() {
    if (!launchFirst(batteryOptimizationIntents()) { startActivity(it) }) {
        toast("Could not open battery settings")
    }
}

/** POST_NOTIFICATIONS is only a runtime permission from Android 13; before that it is granted. */
fun Context.hasNotificationPermission(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

/** Full-screen intents are a special access the user can revoke from Android 14; before that, allowed. */
fun Context.canUseFullScreenIntent(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    } else {
        true
    }

/** A snapshot of the three accesses onboarding cares about, for [OnboardingPlan]. */
fun Context.permissionSnapshot(): PermissionSnapshot = PermissionSnapshot(
    sdkInt = Build.VERSION.SDK_INT,
    notificationsGranted = hasNotificationPermission(),
    fullScreenAllowed = canUseFullScreenIntent(),
    batteryUnrestricted = isIgnoringBatteryOptimizations()
)

fun Context.appDetailsSettingsIntent(): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = "package:$packageName".toUri()
    }

private fun Context.appNotificationSettingsIntent(): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    }

/** The app's notification settings, then its app details page if that cannot be opened. */
fun Context.notificationSettingsIntents(): List<Intent> =
    listOf(appNotificationSettingsIntent(), appDetailsSettingsIntent())

/** Opens this app's notification settings, falling back to its app details page. */
fun Context.openNotificationSettings() {
    try {
        startActivity(appNotificationSettingsIntent())
    } catch (e: Exception) {
        startActivity(appDetailsSettingsIntent())
    }
}

/** The "full-screen intents" special access page (Android 14+), otherwise the app details page. */
fun Context.fullScreenIntentSettingsIntent(): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
            data = "package:$packageName".toUri()
        }
    } else {
        appDetailsSettingsIntent()
    }

/** The full-screen access page, then the app details page if that cannot be opened. */
fun Context.fullScreenIntentSettingsIntents(): List<Intent> =
    listOf(fullScreenIntentSettingsIntent(), appDetailsSettingsIntent())

fun Context.openFullScreenIntentSettings() {
    try {
        startActivity(fullScreenIntentSettingsIntent())
    } catch (e: Exception) {
        startActivity(appDetailsSettingsIntent())
    }
}
