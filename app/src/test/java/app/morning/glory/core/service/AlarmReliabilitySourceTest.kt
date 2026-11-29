package app.morning.glory.core.service

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guards (a JVM test cannot run AlarmManager or a Service) for the choices that keep an
 * alarm ringing. Each one was picked from how AOSP's clock, Fossify Clock and Alarmio do it; take one
 * out and an alarm can silently fail to ring on some phones.
 */
class AlarmReliabilitySourceTest {

    private fun source(path: String) = File("src/main/java/app/morning/glory/$path").readText()

    private val manager = source("core/utils/AppAlarmManager.kt")
    private val service = source("core/service/AlarmService.kt")
    private val receiver = source("core/receivers/AlarmReceiver.kt")
    private val boot = source("core/receivers/BootReceiver.kt")
    private val wakeCheck = source("core/receivers/WakeCheckAlarmReceiver.kt")
    private val notifications = source("core/notifications/AppNotificationManager.kt")
    private val manifest = File("src/main/AndroidManifest.xml").readText()

    @Test
    fun theMainAlarmIsAnAlarmClockDeliveredToAReceiver() {
        assertTrue(manager.contains("alarmManager.setAlarmClock("))
        assertTrue(manager.contains("PendingIntent.getBroadcast"))
        // The wake-check reminder is the only ordinary exact alarm left.
        assertTrue(Regex("setExactAndAllowWhileIdle").findAll(manager).count() == 1)
    }

    @Test
    fun theOldServiceAlarmIsCancelledSoNothingRingsTwice() {
        assertTrue(manager.contains("cancelLegacyAlarm"))
    }

    @Test
    fun tomorrowIsScheduledWhenTheAlarmRingsNotWhenItIsDismissed() {
        assertTrue(receiver.contains("scheduleNextDailyAlarm"))
        assertFalse(service.contains("manageReschedule"))
    }

    @Test
    fun theReceiverKeepsTheCpuAwakeBeforeAnythingElse() {
        assertTrue(receiver.indexOf("AlarmWakeLock.acquire") < receiver.indexOf("AlarmRinger.ring"))
        assertTrue(manifest.contains("android.permission.WAKE_LOCK"))
    }

    @Test
    fun theForegroundNotificationIsShownBeforeAnythingThatCanFail() {
        val fg = service.indexOf("startForeground(NOTIFICATION_ID")
        assertTrue(fg > 0)
        assertTrue(fg < service.indexOf("playAlarmSound()"))
        assertTrue(fg < service.indexOf("startVibration()"))
        assertTrue(fg < service.indexOf("startStepCountingIfLocked()"))
    }

    @Test
    fun theChannelIsRecreatedBeforeTheForegroundNotification() {
        // A channel deleted in system settings makes startForeground crash.
        assertTrue(service.indexOf("createAllChannels") < service.indexOf("startForeground(NOTIFICATION_ID"))
    }

    @Test
    fun aFailingSoundVibrationOrSensorCannotStopTheOthers() {
        assertTrue(service.contains("guarded(\"play the sound\")"))
        assertTrue(service.contains("guarded(\"vibrate\")"))
        assertTrue(service.contains("guarded(\"count steps\")"))
    }

    @Test
    fun aRingKilledByTheSystemRingsAgain() {
        assertTrue(service.contains("START_REDELIVER_INTENT"))
        assertFalse(service.contains("START_STICKY"))
    }

    @Test
    fun theServiceHoldsAndReleasesTheWakeLock() {
        assertTrue(service.contains("AlarmWakeLock.acquire("))
        assertTrue(Regex("AlarmWakeLock\\.release\\(\\)").findAll(service).count() >= 3)
    }

    @Test
    fun theRingingNotificationIsNotHeldBackAndHasNoSoundOfItsOwn() {
        assertTrue(notifications.contains("FOREGROUND_SERVICE_IMMEDIATE"))
        assertTrue(notifications.contains("NotificationChannelType.RINGING.id"))
    }

    @Test
    fun ifTheServiceCannotStartAnInsistentBackupNotificationRings() {
        assertTrue(source("core/service/AlarmRinger.kt").contains("fallBack("))
        assertTrue(notifications.contains("FLAG_INSISTENT"))
    }

    @Test
    fun theSavedAlarmsAreRestoredAfterRebootsUpdatesAndClockChanges() {
        listOf("BOOT_COMPLETED", "MY_PACKAGE_REPLACED", "TIME_SET", "TIMEZONE_CHANGED").forEach {
            assertTrue("manifest listens for $it", manifest.contains("android.intent.action.$it"))
        }
        assertTrue(boot.contains("ACTION_TIMEZONE_CHANGED"))
    }

    @Test
    fun theReminderRegistersTheAlarmAgainAndRemovesItselfAtTheAlarmTime() {
        assertTrue(wakeCheck.contains("AppAlarmManager.scheduleAlarm("))
        assertTrue(wakeCheck.contains("timeoutAfterMillis"))
        assertTrue(notifications.contains("setTimeoutAfter"))
    }

    @Test
    fun theVibrationIsMarkedAsAnAlarm() {
        assertTrue(service.contains("USAGE_ALARM"))
    }

    @Test
    fun registeringAnAlarmAgainKeepsItsSnoozeCount() {
        // Found on a phone: opening the app re-registered a snoozed alarm with snooze count 0, which
        // would have allowed snoozing past the limit.
        assertTrue(manager.contains("snoozeCount = type.savedSnoozeCount()"))
        assertTrue(manager.contains("type.saveSnoozeCount(snoozeCount)"))
    }

    @Test
    fun theAlarmScreenIsAlsoStartedDirectlyWhenThePhoneIsAsleepOrLocked() {
        // Found on a phone: the full-screen intent alone did not put the screen up.
        val ringer = source("core/service/AlarmRinger.kt")
        assertTrue(ringer.contains("openScreenIfDeviceIsIdle"))
        assertTrue(ringer.contains("isKeyguardLocked"))
    }

    @Test
    fun aQuietAlarmIsRaisedBeforeTheSoundStartsAndPutBackAfter() {
        assertTrue(service.indexOf("AlarmVolume.boostIfQuiet") < service.indexOf("guarded(\"play the sound\")"))
        assertTrue(Regex("AlarmVolume\\.restore\\(").findAll(service).count() >= 2)
    }
}
