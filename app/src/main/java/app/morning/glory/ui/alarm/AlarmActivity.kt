package app.morning.glory.ui.alarm

import app.morning.glory.core.alarmlog.AlarmLog
import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import androidx.activity.enableEdgeToEdge
import app.morning.glory.core.lock.AlarmLock
import app.morning.glory.core.lock.AlarmLocks
import app.morning.glory.core.service.AlarmRinger
import app.morning.glory.core.service.AlarmService
import app.morning.glory.core.utils.AlarmType
import app.morning.glory.core.utils.AppAlarmManager
import app.morning.glory.core.utils.AppPreferences
import app.morning.glory.ui.theme.MorningGloryTheme

class AlarmActivity : ComponentActivity() {

    private lateinit var alarmService: AlarmService
    private var isBound = false

    /**
     * Opened from Settings to show how the alarm screen looks: no sound, no service, no lock-screen
     * flags; Stop and Snooze simply close it.
     */
    private var isPreview = false

    private val connection = object : ServiceConnection {

        override fun onServiceConnected(className: ComponentName, service: IBinder) {
            val binder = service as AlarmService.LocalBinder
            alarmService = binder.getService()
            isBound = true
        }

        override fun onServiceDisconnected(arg0: ComponentName) {
            isBound = false
        }
    }

    override fun onStart() {
        super.onStart()
        if (isPreview) return
        val intent = Intent(this, AlarmService::class.java)
        bindService(intent, connection, BIND_AUTO_CREATE)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isBound) {
            unbindService(connection)
            isBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The alarm screen is always dark, so the system bars always get light icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        AppPreferences.init(this)

        isPreview = intent.getBooleanExtra(PREVIEW_EXTRA_KEY, false)

        // Turn on the screen and show on lock screen
        if (!isPreview) turnScreenOnAndShowWhenLocked()

        val alarmTypeString = intent.getStringExtra(AppAlarmManager.ALARM_TYPE_EXTRA_KEY)
        val alarmType = AlarmType.valueOfOrNull(alarmTypeString) ?: AlarmType.NAP

        val snoozeCount = intent.getIntExtra(
            AppAlarmManager.SNOOZE_COUNT_EXTRA_KEY,
            0
        )

        if (!isPreview) {
            AlarmLog.add(this, "AlarmActivity", "alarm screen opened ($alarmType)" + if (intent.getBooleanExtra(AlarmRinger.START_SERVICE_EXTRA_KEY, false)) " from the backup notification" else "")
            startServiceIfOpenedFromBackup(alarmType, snoozeCount)
            closeWhenTheAlarmIsStoppedElsewhere()
        }

        val style = AppPreferences.alarmScreenStyle
        // A preview from Settings only shows the look, so it never asks for a scan or for steps.
        val lock = if (isPreview) AlarmLock.None else AlarmLocks.current(this, alarmType)

        setContent {
            MorningGloryTheme(darkTheme = true) {
                AlarmScreen(
                    style = style,
                    lock = lock,
                    onDismiss = {
                        if (!isPreview && isBound) {
                            alarmService.dismissAlarm()
                        }
                        finish()
                    },
                    snoozeCount = snoozeCount,
                    onSnooze = {
                        if (!isPreview && isBound) {
                            alarmService.snoozeAndDismissAlarm()
                        }
                        finish()
                    }
                )
            }
        }
    }

    /**
     * The backup alarm notification opens this screen when the alarm service could not start. This
     * screen is visible, so it may start the service, and the alarm then rings normally.
     */
    private fun startServiceIfOpenedFromBackup(alarmType: AlarmType, snoozeCount: Int) {
        if (!intent.getBooleanExtra(AlarmRinger.START_SERVICE_EXTRA_KEY, false)) return
        if (AlarmService.isRunning) return
        AlarmRinger.startService(this, alarmType, snoozeCount)
    }

    /** The notification's Stop and Snooze end the alarm without this screen; it should go too. */
    private fun closeWhenTheAlarmIsStoppedElsewhere() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                var wasRinging = AlarmService.ringing.value
                AlarmService.ringing.collect { ringing ->
                    if (wasRinging && !ringing) finish()
                    if (ringing) wasRinging = true
                }
            }
        }
    }

    private fun turnScreenOnAndShowWhenLocked() {
        // Set window flags to show on lock screen and keep screen on
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )

        // Dismiss keyguard if needed
        val keyguardManager = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            keyguardManager.requestDismissKeyguard(this, null)
        }
    }

    companion object {
        /** Boolean extra: show the screen as a silent preview from Settings. */
        const val PREVIEW_EXTRA_KEY = "preview"
    }
}
