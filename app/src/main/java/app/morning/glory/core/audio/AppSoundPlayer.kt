package app.morning.glory.core.audio

import app.morning.glory.core.alarmlog.AlarmLog
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import app.morning.glory.R

/**
 * A unified class for handling audio playback for both alarm sounds and UI previews.
 * This class manages a single MediaPlayer instance to prevent resource conflicts.
 */
class AppSoundPlayer(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var isSoundPlaying = false
    private var focusRequest: AudioFocusRequest? = null

    private val alarmAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /**
     * An enum to distinguish between the two playback contexts.
     */
    enum class PlaybackMode {
        ALARM, // For the actual alarm: looping.
        PREVIEW // For the ringtone picker: non-looping.
    }

    /**
     * Plays a sound from the given URI for the alarm.
     * The sound will loop until stop() is called.
     */
    fun playAlarm(ringtoneUri: Uri) {
        startPlayback(ringtoneUri, PlaybackMode.ALARM)
    }

    /**
     * Plays a sound from the given URI as a preview.
     * If another sound is already playing, it will be stopped first.
     * The sound will not loop.
     */
    fun playPreview(uri: Uri) {
        // The core logic from RingtoneHelper: stop previous sound before playing the new one.
        stop()
        startPlayback(uri, PlaybackMode.PREVIEW)
    }

    /**
     * The sounds an alarm tries in turn when one cannot be played (deleted file, revoked access,
     * a decoder that fails): the chosen one, the sound bundled with the app, the system's alarm
     * sound. An alarm that is silent because of a broken ringtone is the worst way to fail.
     */
    private fun alarmFallbacks(): List<Uri> = listOfNotNull(
        getDefaultRingtoneUri(context),
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    )

    private fun requestAlarmFocus() {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(alarmAttributes)
                .setOnAudioFocusChangeListener { }
                .build()
            audioManager.requestAudioFocus(request)
            focusRequest = request
        } catch (e: Exception) {
            Log.w(TAG, "Could not take audio focus; playing anyway", e)
        }
    }

    private fun abandonAlarmFocus() {
        val request = focusRequest ?: return
        focusRequest = null
        try {
            (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(request)
        } catch (e: Exception) {
            Log.w(TAG, "Could not give audio focus back", e)
        }
    }

    private fun startPlayback(uri: Uri, mode: PlaybackMode, fallbackIndex: Int = -1) {
        if (fallbackIndex < 0 && isSoundPlaying) {
            Log.d(TAG, "Player is already active. Ignoring new request for now.")
            // Or call stop() here if you always want to interrupt.
            // For this design, playPreview calls stop() explicitly.
            return
        }

        if (mode == PlaybackMode.ALARM && focusRequest == null) requestAlarmFocus()

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(alarmAttributes)

                setDataSource(context, uri)

                setOnPreparedListener { player ->
                    isSoundPlaying = true
                    // Configure looping based on the mode
                    player.isLooping = (mode == PlaybackMode.ALARM)
                    player.start()
                    if (mode == PlaybackMode.ALARM) AlarmLog.add(context, TAG, "alarm sound playing")
                }

                setOnErrorListener { _, what, extra ->
                    AlarmLog.add(context, TAG, "MediaPlayer error what=$what extra=$extra for $uri")
                    playNextFallback(mode, fallbackIndex)
                    true // Error was handled
                }

                setOnCompletionListener {
                    // Only relevant for non-looping sounds (PREVIEW)
                    Log.d(TAG, "Playback completed.")
                    resetPlayerState()
                }

                prepareAsync()
            }
        } catch (e: Exception) {
            AlarmLog.add(context, TAG, "could not start $uri", e)
            playNextFallback(mode, fallbackIndex)
        }
    }

    /** A failed alarm sound moves on to the next one; a failed preview just stops. */
    private fun playNextFallback(mode: PlaybackMode, failedIndex: Int) {
        mediaPlayer?.release()
        mediaPlayer = null
        resetPlayerState()
        if (mode != PlaybackMode.ALARM) return

        val next = failedIndex + 1
        val fallbacks = alarmFallbacks()
        if (next >= fallbacks.size) {
            AlarmLog.add(context, TAG, "no alarm sound could be played")
            return
        }
        AlarmLog.add(context, TAG, "trying fallback alarm sound #$next")
        startPlayback(fallbacks[next], mode, next)
    }

    /**
     * Stops the currently playing sound, regardless of mode.
     */
    fun stop() {
        if (!isSoundPlaying && mediaPlayer == null) {
            Log.d(TAG, "Player is not active. Nothing to stop.")
            return
        }

        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
            }
        } catch (e: IllegalStateException) {
            Log.e(TAG, "Error stopping MediaPlayer (likely already stopped or released)", e)
        } finally {
            releaseMediaPlayer() // Clean up resources after stopping
        }
    }

    /**
     * Stops the player and Releases all resources associated with the MediaPlayer.
     * Should be called when the player is no longer needed (e.g., in onDestroy of a Service/Activity).
     */
    fun release() {
        stop()
        releaseMediaPlayer()
    }

    private fun releaseMediaPlayer() {
        mediaPlayer?.release()
        mediaPlayer = null
        resetPlayerState()
        abandonAlarmFocus()
        Log.d(TAG, "MediaPlayer released.")
    }


    private fun resetPlayerState() {
        isSoundPlaying = false
    }

    companion object {
        private const val TAG = "SoundPlayer"

        fun getDefaultRingtoneUri(context: Context): Uri {
            // Return the default alarm sound URI
            return "android.resource://${context.packageName}/${R.raw.alarm_sound}".toUri()
        }
    }
}