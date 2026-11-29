package app.morning.glory.core.audio

import android.content.Context
import android.media.AudioManager
import app.morning.glory.core.alarmlog.AlarmLog
import app.morning.glory.core.utils.AppPreferences

/**
 * A muted or very quiet alarm is the most common reason an alarm "did not go off". When one starts
 * ringing with the alarm volume below half, the volume is raised to half for the ring and put back
 * afterwards. A volume the user turned up themselves is never lowered.
 */
object AlarmVolume {
    private const val TAG = "AlarmVolume"

    /** The volume an alarm should ring at, or null when [current] is already loud enough. */
    fun boostedVolume(current: Int, max: Int): Int? {
        if (max <= 0) return null
        val half = (max + 1) / 2
        return if (current < half) half else null
    }

    /** Whether to put the volume back: only when it is still where the boost left it. */
    fun shouldRestore(current: Int, boostedTo: Int, original: Int): Boolean =
        original >= 0 && current == boostedTo

    fun boostIfQuiet(context: Context) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val current = audio.getStreamVolume(AudioManager.STREAM_ALARM)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val target = boostedVolume(current, max) ?: return

        // Keep the first original if a boost was never undone (the process died mid-ring).
        if (AppPreferences.alarmVolumeToRestore < 0) AppPreferences.alarmVolumeToRestore = current
        AppPreferences.alarmVolumeBoostedTo = target
        audio.setStreamVolume(AudioManager.STREAM_ALARM, target, 0)
        AlarmLog.add(context, TAG, "alarm volume was $current/$max, raised to $target")
    }

    /** Puts the volume back after a ring; safe to call when nothing was boosted. */
    fun restore(context: Context) {
        val original = AppPreferences.alarmVolumeToRestore
        if (original < 0) return
        val boostedTo = AppPreferences.alarmVolumeBoostedTo
        AppPreferences.alarmVolumeToRestore = -1
        try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val current = audio.getStreamVolume(AudioManager.STREAM_ALARM)
            if (shouldRestore(current, boostedTo, original)) {
                audio.setStreamVolume(AudioManager.STREAM_ALARM, original, 0)
                // Some phones keep the alarm stream above a floor for apps, so say what it really is.
                val now = audio.getStreamVolume(AudioManager.STREAM_ALARM)
                AlarmLog.add(context, TAG, "alarm volume put back to $original" + if (now != original) " (the phone kept it at $now)" else "")
            }
        } catch (e: Exception) {
            AlarmLog.add(context, TAG, "could not put the alarm volume back", e)
        }
    }
}
