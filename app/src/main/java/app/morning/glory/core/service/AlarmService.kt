package app.morning.glory.core.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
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
import app.morning.glory.core.extensions.applyLocalTime
import app.morning.glory.core.lock.AlarmLock
import app.morning.glory.core.lock.AlarmLocks
import app.morning.glory.core.lock.StepCounter
import app.morning.glory.core.lock.StepProgress
import app.morning.glory.core.notifications.AppNotificationManager
import app.morning.glory.core.receivers.WakeCheckAlarmReceiver
import app.morning.glory.core.utils.AlarmType
import app.morning.glory.core.utils.AppAlarmManager
import app.morning.glory.core.utils.AppPreferences
import app.morning.glory.core.utils.CustomActions
import app.morning.glory.ui.alarm.AlarmActivity
import java.util.Calendar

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
    }

    /// Creates the service and initiate the alarm sound player
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun onCreate() {
        super.onCreate()
        appSoundPlayer = AppSoundPlayer(this)
    }

    /// On Trigger: Start playing the sound and show the notification
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == CustomActions.alarmTriggered(applicationContext)) {
            if (isRunning) {
                Log.d("AlarmService", "Alarm already running")
                return START_STICKY
            }

            AppPreferences.init(applicationContext)

            val alarmTypeString = intent.getStringExtra(AppAlarmManager.ALARM_TYPE_EXTRA_KEY)
            activeAlarmType = AlarmType.valueOfOrNull(alarmTypeString) ?: run {
                // Stop service if alarm type wasn't received.. bad intent
                appSoundPlayer.stop()
                stopSelf()
                return START_NOT_STICKY
            }

            activeSnoozeCount = intent.getIntExtra(AppAlarmManager.SNOOZE_COUNT_EXTRA_KEY, 0)

            // A new alarm starts a new walk (a snoozed alarm that rings again begins from zero).
            // Reset before the screen opens so it never shows the last alarm's steps.
            progress.reset()

            // Start in foreground with a notification
            startForeground(111, createNotification())

            // Cancel any pre-alarm notifications
            AppNotificationManager.getNotificationManager(applicationContext)
                .cancel(WakeCheckAlarmReceiver.WAKE_CHECK_ALARM_CODE)

            // Start playing the alarm sound
            playAlarmSound()

            // Start vibration
            startVibration()

            startStepCountingIfLocked()

            isRunning = true
        }

        return START_STICKY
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

        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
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

        // Clear the saved alarm time and reschedule in case of sleep alarm
        when (activeAlarmType) {
            AlarmType.SLEEP -> {
                AppPreferences.sleepAlarmTime = null
                manageReschedule()
            }

            AlarmType.NAP -> AppPreferences.napAlarmTime = null
            null -> {}
        }


        // Stop foreground and then service
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        isRunning = false
        activeAlarmType = null
        activeSnoozeCount = 0
    }

    /// Check for daily time presence and set new alarm
    private fun manageReschedule() {
        val dailyAlarm = AppPreferences.dailyAlarm
        if (dailyAlarm != null) {
            val scheduleTime = Calendar.getInstance().applyLocalTime(dailyAlarm)
            scheduleTime.add(Calendar.HOUR_OF_DAY, 24)
            AppAlarmManager.scheduleAlarm(
                applicationContext,
                scheduleTime,
                AlarmType.SLEEP
            )
        }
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

        return AppNotificationManager.createAlarmNotification(
            context = this,
            fullScreenPendingIntent = fullScreenPendingIntent
        )
    }
}
