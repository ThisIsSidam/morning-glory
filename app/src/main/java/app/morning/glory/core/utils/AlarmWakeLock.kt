package app.morning.glory.core.utils

import android.content.Context
import android.os.PowerManager

/**
 * Keeps the CPU awake while an alarm is being started and while it rings. Without it the phone can
 * fall back asleep between the alarm firing and the sound starting, or while the sound plays with
 * the screen off. Every hold has a timeout, so a bug can never drain the battery.
 */
object AlarmWakeLock {
    private const val TAG = "MorningGlory:AlarmWakeLock"

    private var lock: PowerManager.WakeLock? = null

    @Synchronized
    fun acquire(context: Context, timeoutMillis: Long) {
        val held = lock
        if (held != null && held.isHeld) {
            // Extend rather than stack: the alarm service and the receiver share one lock.
            held.acquire(timeoutMillis)
            return
        }
        val power = context.applicationContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        lock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG).apply {
            setReferenceCounted(false)
            acquire(timeoutMillis)
        }
    }

    @Synchronized
    fun release() {
        lock?.let { if (it.isHeld) it.release() }
        lock = null
    }
}
