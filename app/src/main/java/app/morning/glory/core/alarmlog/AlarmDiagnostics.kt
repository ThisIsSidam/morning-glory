package app.morning.glory.core.alarmlog

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import app.morning.glory.core.extensions.canUseFullScreenIntent
import app.morning.glory.core.extensions.hasNotificationPermission
import app.morning.glory.core.notifications.NotificationChannelType

/**
 * One line describing everything the phone could be blocking, written to the log each time an
 * alarm fires so that a failure can be tied to a setting afterwards.
 */
object AlarmDiagnostics {

    fun snapshot(context: Context): String {
        val parts = mutableListOf<String>()
        fun part(name: String, read: () -> Any?) {
            parts += "$name=" + try { read() } catch (e: Exception) { "?" }
        }

        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val notifications = context.getSystemService(NotificationManager::class.java)

        part("battery-unrestricted") { power.isIgnoringBatteryOptimizations(context.packageName) }
        part("idle") { power.isDeviceIdleMode }
        part("powersave") { power.isPowerSaveMode }
        part("notifications") { context.hasNotificationPermission() && notifications.areNotificationsEnabled() }
        part("fullscreen") { context.canUseFullScreenIntent() }
        part("exact") {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
        }
        part("ringing-channel") { notifications.getNotificationChannel(NotificationChannelType.RINGING.id)?.importance ?: "missing" }
        part("dnd") { notifications.currentInterruptionFilter }
        part("alarm-volume") { "${audio.getStreamVolume(AudioManager.STREAM_ALARM)}/${audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)}" }
        part("ringer") { audio.ringerMode }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            part("standby-bucket") {
                (context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager).appStandbyBucket
            }
        }
        part("sdk") { Build.VERSION.SDK_INT }
        part("device") { "${Build.MANUFACTURER} ${Build.MODEL}" }
        return parts.joinToString(" ")
    }
}
