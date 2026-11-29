package app.morning.glory.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.annotation.StringRes
import app.morning.glory.R

enum class NotificationChannelType(
    val id: String,
    @StringRes private val nameResId: Int,
    @StringRes private val descriptionResId: Int,
    val importance: Int = NotificationManager.IMPORTANCE_DEFAULT
) {
    /** The "dismiss if you are already awake" reminder before the alarm. */
    ALARMS(
        "alarms",
        R.string.channel_alarms_name,
        R.string.channel_alarms_description,
        NotificationManager.IMPORTANCE_HIGH
    ),

    /**
     * The notification that carries the ringing alarm (the foreground service and the full-screen
     * screen). Silent on purpose: the service plays the sound itself, and a second sound from the
     * notification would fight it.
     */
    RINGING(
        "alarm_ringing",
        R.string.channel_ringing_name,
        R.string.channel_ringing_description,
        NotificationManager.IMPORTANCE_HIGH
    ),

    /**
     * Last resort when the alarm service cannot start: the system itself plays the default alarm
     * sound for this notification, so the alarm is never fully silent.
     */
    FALLBACK(
        "alarm_fallback",
        R.string.channel_fallback_name,
        R.string.channel_fallback_description,
        NotificationManager.IMPORTANCE_HIGH
    ),
    GENERAL(
        "general",
        R.string.channel_general_name,
        R.string.channel_general_description
    );

    fun getName(context: Context): String = context.getString(nameResId)
    fun getDescription(context: Context): String = context.getString(descriptionResId)

    companion object {
        /**
         * Safe to call again and again: an existing channel is left as the user has set it. Called
         * before every alarm notification too, because a channel the user deleted in system
         * settings would otherwise make the foreground service crash with "bad notification".
         */
        fun createAllChannels(context: Context) {
            val notificationManager = context.getSystemService(NotificationManager::class.java)

            entries.forEach { channelType ->
                val channel = NotificationChannel(
                    channelType.id,
                    channelType.getName(context),
                    channelType.importance
                ).apply {
                    description = channelType.getDescription(context)
                    when (channelType) {
                        ALARMS -> {
                            enableVibration(true)
                            enableLights(true)
                        }
                        RINGING -> {
                            setSound(null, null)
                            enableVibration(false)
                            enableLights(true)
                            setBypassDnd(true)
                            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                        }
                        FALLBACK -> {
                            setSound(
                                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_ALARM)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build()
                            )
                            enableVibration(true)
                            vibrationPattern = longArrayOf(0, 800, 400)
                            enableLights(true)
                            setBypassDnd(true)
                            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                        }
                        GENERAL -> {
                            enableVibration(false)
                        }
                    }
                }
                notificationManager.createNotificationChannel(channel)
            }
        }
    }
}
