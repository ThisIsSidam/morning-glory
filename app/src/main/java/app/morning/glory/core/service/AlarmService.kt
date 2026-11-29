package app.morning.glory.core.service

import app.morning.glory.core.audio.AlarmVolume
import app.morning.glory.core.alarmlog.AlarmLog
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.annotation.RequiresApi
import app.morning.glory.core.audio.AppSoundPlayer
import app.morning.glory.core.audio.RingtonePool
import app.morning.glory.core.lock.AlarmLock
import app.morning.glory.core.lock.AlarmLocks
import app.morning.glory.core.lock.StepCounter
import app.morning.glory.core.lock.StepProgress
import app.morning.glory.core.notifications.AppNotificationManager
import app.morning.glory.core.notifications.NotificationChannelType
import app.morning.glory.core.receivers.WakeCheckAlarmReceiver
import app.morning.glory.core.utils.AlarmType
import app.morning.glory.core.utils.AlarmWakeLock
import app.morning.glory.core.utils.AppAlarmManager
import app.morning.glory.core.utils.AppPreferences
import app.morning.glory.core.utils.CustomActions
import app.morning.glory.ui.alarm.AlarmActivity
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AlarmService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): AlarmService = this@AlarmService
    }

    private val localBinder = LocalBinder()

    override fun onBind(intent: Intent?): IBinder = localBinder

    private lateinit var appSoundPlayer: AppSoundPlayer
    private var vibrator: Vibrator? = null

    private var stepCounter: StepCounter? = null
    private val handler = Handler(Looper.getMainLooper())

    companion object {
        var isRunning = false
        var activeAlarmType: AlarmType? = null
        var activeSnoozeCount: Int = 0

        /** How far the Steps lock's walk has got; read by the alarm screen. */
        val progress = StepProgress()

        /** How long the alarm stays on after the goal was walked, if the alarm screen does not stop it first. */
        private const val GOAL_REACHED_GRACE_MILLIS = 3_000L

        /** The foreground notification's id; see [AppNotificationManager.ALARM_NOTIFICATION_ID]. */
        private const val NOTIFICATION_ID = AppNotificationManager.ALARM_NOTIFICATION_ID

        /** Sent by the notification's buttons. */
        const val ACTION_SNOOZE = "app.morning.glory.action.SNOOZE_ALARM"
        const val ACTION_STOP = "app.morning.glory.action.STOP_ALARM"

        /** Longest the CPU is held awake for one ring; a safety net, the alarm itself never times out. */
        private const val RING_WAKE_LOCK_MILLIS = 15 * 60 * 1000L

        private val _ringing = MutableStateFlow(false)

        /**
         * True from the moment the alarm rings until it is stopped or snoozed, by whoever did it.
         * The alarm screen watches it so it closes when the notification's Stop or Snooze is used.
         */
        val ringing: StateFlow<Boolean> = _ringing
    }

    /// Creates the service and initiate the alarm sound player
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun onCreate() {
        super.onCreate()
        appSoundPlayer = AppSoundPlayer(this)
    }

    /// On Trigger: show the notification first, then start the sound, vibration and the rest
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SNOOZE -> {
                snoozeAndDismissAlarm()
                stopSelfIfIdle()
                return START_NOT_STICKY
            }

            ACTION_STOP -> {
                dismissAlarm()
                stopSelfIfIdle()
                return START_NOT_STICKY
            }

            CustomActions.alarmTriggered(applicationContext) -> {}

            else -> {
                // Nothing to ring for (a restart without an intent).
                stopSelfIfIdle()
                return START_NOT_STICKY
            }
        }

        if (isRunning) {
            AlarmLog.add(applicationContext, "AlarmService", "start ignored: an alarm is already ringing")
            return START_REDELIVER_INTENT
        }

        AppPreferences.init(applicationContext)
        AlarmLog.add(
            applicationContext, "AlarmService",
            "starting" + if (flags and START_FLAG_REDELIVERY != 0) " (redelivered after the system stopped it)" else ""
        )

        val alarmTypeString = intent?.getStringExtra(AppAlarmManager.ALARM_TYPE_EXTRA_KEY)
        activeAlarmType = AlarmType.valueOfOrNull(alarmTypeString)
        activeSnoozeCount = intent?.getIntExtra(AppAlarmManager.SNOOZE_COUNT_EXTRA_KEY, 0) ?: 0

        // A new alarm starts a new walk (a snoozed alarm that rings again begins from zero).
        // Reset before the screen opens so it never shows the last alarm's steps.
        progress.reset()

        // The foreground notification comes first and before anything that could fail: the system
        // gives a few seconds to show it, and it is what carries the full-screen alarm screen.
        // The channel is made here too, because a channel the user deleted would crash this call.
        try {
            NotificationChannelType.createAllChannels(this)
            startForeground(NOTIFICATION_ID, createNotification())
        } catch (e: Exception) {
            AlarmLog.add(applicationContext, "AlarmService", "could not go foreground", e)
            val type = activeAlarmType
            activeAlarmType = null
            if (type != null) AlarmRinger.fallBack(applicationContext, type, activeSnoozeCount)
            AlarmWakeLock.release()
            stopSelf()
            return START_NOT_STICKY
        }

        if (activeAlarmType == null) {
            // A bad intent: nothing to ring for.
            stopSelf()
            return START_NOT_STICKY
        }

        // Keep the CPU awake for as long as the alarm rings.
        AlarmWakeLock.acquire(applicationContext, RING_WAKE_LOCK_MILLIS)

        // Cancel any pre-alarm notifications
        guarded("clear the reminder") {
            AppNotificationManager.getNotificationManager(applicationContext)
                .cancel(WakeCheckAlarmReceiver.WAKE_CHECK_ALARM_CODE)
        }

        // Each of these can fail on some phones; none may stop the others.
        guarded("raise a quiet alarm volume") { AlarmVolume.boostIfQuiet(applicationContext) }
        guarded("play the sound") { playAlarmSound() }
        guarded("vibrate") { startVibration() }
        guarded("count steps") { startStepCountingIfLocked() }

        isRunning = true
        _ringing.value = true
        AlarmLog.add(applicationContext, "AlarmService", "ringing: ${activeAlarmType}, snooze $activeSnoozeCount")

        return START_REDELIVER_INTENT
    }

    private inline fun guarded(what: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            AlarmLog.add(applicationContext, "AlarmService", "could not $what", e)
        }
    }

    private fun stopSelfIfIdle() {
        if (!isRunning) stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        dismissAlarm()
    }

    private fun startVibration() {
        if (AppPreferences.vibrationMode == "None") return

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager =
                getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }

        val pattern = when (AppPreferences.vibrationMode) {
            "Heavy" -> longArrayOf(0, 800, 400)
            else -> longArrayOf(0, 400, 800) // Light
        }

        // Marked as an alarm: without it Android may ignore a vibration started in the background.
        @Suppress("DEPRECATION")
        vibrator?.vibrate(
            VibrationEffect.createWaveform(pattern, 0),
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
    }

    private fun stopVibration() {
        vibrator?.cancel()
        vibrator = null
    }

    /// RingtonePool decides what plays: a random visible sound if randomize is on,
    /// otherwise the selected one (the default sound may have been removed by the user)
    private fun playAlarmSound() {
        appSoundPlayer.playAlarm(RingtonePool.pickForAlarm(this))
    }

    /// Counts steps while a sleep alarm with the Steps lock rings, so the count goes on with the
    /// screen off. Without a working sensor the screen falls back to a plain Stop button.
    private fun startStepCountingIfLocked() {
        val type = activeAlarmType ?: return
        val lock = AlarmLocks.current(this, type) as? AlarmLock.Steps ?: return

        val counter = StepCounter(applicationContext) { steps -> onStepsCounted(steps, lock.goal) }
        if (counter.start()) {
            stepCounter = counter
        } else {
            Log.w("AlarmService", "No step sensor could be started; the alarm falls back to Stop")
            progress.fail()
        }
    }

    /// Reaching the goal silences the alarm at once. The screen shows "Good morning" and stops the
    /// alarm; if it is not there to, the alarm stops itself shortly after.
    private fun onStepsCounted(steps: Int, goal: Int) {
        progress.update(steps)
        if (steps >= goal && !progress.goalReached.value) {
            progress.reach()
            stopStepCounting()
            appSoundPlayer.stop()
            stopVibration()
            handler.postDelayed({ stopSelf() }, GOAL_REACHED_GRACE_MILLIS)
        }
    }

    private fun stopStepCounting() {
        stepCounter?.stop()
        stepCounter = null
    }

    /// If running, stop the alarm sound and remove the foreground notification,
    /// then stop the service
    fun dismissAlarm() {
        if (!isRunning) return

        stopStepCounting()
        handler.removeCallbacksAndMessages(null)
        appSoundPlayer.release()
        stopVibration()
        AlarmWakeLock.release()
        AlarmVolume.restore(applicationContext)
        AlarmLog.add(applicationContext, "AlarmService", "stopped ($activeAlarmType)")

        // A daily alarm was set for tomorrow the moment this one rang; this only makes sure of it.
        // A one-off alarm is over and its saved time goes.
        when (activeAlarmType) {
            AlarmType.SLEEP -> AppAlarmManager.ensureNextAlarm(applicationContext)

            AlarmType.NAP -> AppPreferences.napAlarmTime = null
            null -> {}
        }


        // Stop foreground and then service
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        isRunning = false
        _ringing.value = false
        activeAlarmType = null
        activeSnoozeCount = 0
    }

    /**
     * Snooze the alarm and dismiss it.
     */
    fun snoozeAndDismissAlarm() {
        if (!isRunning) return

        Log.d("AlarmService", "Snooze count: $activeSnoozeCount")
        stopStepCounting()
        handler.removeCallbacksAndMessages(null)
        appSoundPlayer.stop()
        stopVibration()
        AlarmWakeLock.release()
        AlarmVolume.restore(applicationContext)
        AlarmLog.add(applicationContext, "AlarmService", "snoozed ($activeAlarmType)")

        val time = Calendar.getInstance()
        time.add(Calendar.MINUTE, AppPreferences.snoozeDurationMinutes)
        AppAlarmManager.snoozeAlarm(
            applicationContext,
            time,
            activeAlarmType!!,
            activeSnoozeCount + 1
        )

        // Stop foreground and then service
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        isRunning = false
        _ringing.value = false
        activeAlarmType = null
        activeSnoozeCount = 0
    }

    /// Notification for foreground service and the Alarm
    private fun createNotification(): Notification {

        // Intent to open the AlarmActivity when the notification is clicked
        val fullScreenIntent = Intent(this, AlarmActivity::class.java)
            .putExtra(AppAlarmManager.ALARM_TYPE_EXTRA_KEY, activeAlarmType?.name)
            .putExtra(AppAlarmManager.SNOOZE_COUNT_EXTRA_KEY, activeSnoozeCount)
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            0,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Snooze is always open on the alarm screen, so it is open here too. Stop is only offered when
        // nothing locks the dismissal (a QR or Steps lock is only ever opened from the screen).
        val type = activeAlarmType
        val unlocked = type == null || AlarmLocks.current(this, type).let {
            it is AlarmLock.None || it is AlarmLock.StepsUnavailable
        }

        return AppNotificationManager.createAlarmNotification(
            context = this,
            fullScreenPendingIntent = fullScreenPendingIntent,
            snoozeIntent = actionPendingIntent(ACTION_SNOOZE, 2),
            stopIntent = if (unlocked) actionPendingIntent(ACTION_STOP, 3) else null
        )
    }

    private fun actionPendingIntent(action: String, requestCode: Int): PendingIntent =
        PendingIntent.getService(
            this,
            requestCode,
            Intent(this, AlarmService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
