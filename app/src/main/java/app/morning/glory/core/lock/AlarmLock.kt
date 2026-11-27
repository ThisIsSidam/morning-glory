package app.morning.glory.core.lock

import app.morning.glory.core.utils.AlarmType

/** Whether the phone can count steps for the Steps lock right now. */
enum class StepsAvailability {
    READY,

    /** The Physical activity permission is off. */
    NO_PERMISSION,

    /** The phone has no step sensor, or it could not be started. */
    NO_SENSOR
}

/** What the ringing alarm asks for before it stops. */
sealed interface AlarmLock {
    /** The ordinary Stop button. */
    data object None : AlarmLock

    /** Scan [code] to stop. */
    data class Qr(val code: String) : AlarmLock

    /** Walk [goal] steps to stop. */
    data class Steps(val goal: Int) : AlarmLock

    /** Steps were chosen but cannot be counted, so the alarm gets a plain Stop and says why. */
    data class StepsUnavailable(val reason: StepsAvailability) : AlarmLock

    companion object {
        /**
         * The lock for an alarm. Only sleep alarms are locked. Steps that cannot be counted never
         * trap the user (see [StepsUnavailable]), and a QR lock without a saved code is no lock.
         */
        fun resolve(
            mode: LockMode,
            alarmType: AlarmType,
            qrCode: String?,
            stepGoal: Int,
            steps: StepsAvailability
        ): AlarmLock {
            if (alarmType != AlarmType.SLEEP) return None
            return when (mode) {
                LockMode.OFF -> None
                LockMode.QR -> if (qrCode.isNullOrEmpty()) None else Qr(qrCode)
                LockMode.STEPS ->
                    if (steps == StepsAvailability.READY) Steps(StepGoal.coerce(stepGoal))
                    else StepsUnavailable(steps)
            }
        }
    }
}
