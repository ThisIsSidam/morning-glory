package app.morning.glory.core.lock

/** How a sleep alarm is dismissed. Only one lock is active at a time. */
enum class LockMode(val key: String, val label: String) {
    OFF("off", "Off"),
    QR("qr", "QR code"),
    STEPS("steps", "Steps");

    /** One line for the Settings row: what stopping a sleep alarm takes in this mode. */
    fun summary(stepGoal: Int): String = when (this) {
        OFF -> "Stop the alarm with a button"
        QR -> "Scan a QR code to stop it"
        STEPS -> "Walk $stepGoal steps to stop it"
    }

    companion object {
        /**
         * The mode to use for the [stored] value. Nothing stored means the setting predates the
         * choice, when a saved QR code was the lock; anything unrecognised counts as off.
         */
        fun resolve(stored: String?, hasQrCode: Boolean): LockMode {
            if (stored == null) return if (hasQrCode) QR else OFF
            return entries.firstOrNull { it.key == stored } ?: OFF
        }
    }
}
