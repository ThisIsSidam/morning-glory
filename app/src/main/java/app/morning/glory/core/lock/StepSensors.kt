package app.morning.glory.core.lock

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import app.morning.glory.core.utils.AlarmType
import app.morning.glory.core.utils.AppPreferences

/** What the phone offers for counting steps, and whether the app may use it. */
object StepSensors {

    /** The Physical activity permission; Android only asks for it from version 10. */
    fun permissionGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) ==
                PackageManager.PERMISSION_GRANTED

    fun hasSensor(context: Context): Boolean {
        val manager = context.getSystemService(SensorManager::class.java) ?: return false
        return manager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null ||
                manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    }

    /** A missing sensor is reported before a missing permission, as only the permission can be fixed. */
    fun availability(context: Context): StepsAvailability = when {
        !hasSensor(context) -> StepsAvailability.NO_SENSOR
        !permissionGranted(context) -> StepsAvailability.NO_PERMISSION
        else -> StepsAvailability.READY
    }
}

/** The lock a ringing alarm has right now, from the saved settings and what the phone can count. */
object AlarmLocks {
    fun current(context: Context, alarmType: AlarmType): AlarmLock = AlarmLock.resolve(
        mode = AppPreferences.lockMode,
        alarmType = alarmType,
        qrCode = AppPreferences.alarmCode,
        stepGoal = AppPreferences.stepGoal,
        steps = StepSensors.availability(context)
    )
}

/**
 * Counts steps from the phone's step sensor between [start] and [stop], reporting the total since
 * [start] to [onSteps] on the main thread. A step detector is preferred (it reports each step as it
 * happens), a step counter is the fallback.
 */
class StepCounter(context: Context, private val onSteps: (Int) -> Unit) {
    private val manager: SensorManager? = context.applicationContext.getSystemService(SensorManager::class.java)
    private var listener: SensorEventListener? = null

    /** Starts counting from zero. Returns false when no step sensor could be started. */
    fun start(): Boolean {
        stop()
        val manager = manager ?: return false
        val detector = manager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        val sensor = detector ?: manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return false
        val isDetector = detector != null

        val tally = StepTally()
        val newListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (isDetector) tally.onDetected() else tally.onCounter(event.values[0])
                onSteps(tally.steps)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val registered = try {
            manager.registerListener(newListener, sensor, SensorManager.SENSOR_DELAY_UI)
        } catch (_: SecurityException) {
            false
        }
        if (!registered) return false
        listener = newListener
        return true
    }

    fun stop() {
        listener?.let { manager?.unregisterListener(it) }
        listener = null
    }
}
