package app.morning.glory.core.service

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Source-level guards (a JVM test cannot start a Service) for the step counting of the Steps lock. */
class AlarmServiceStepsSourceTest {

    private val service = File("src/main/java/app/morning/glory/core/service/AlarmService.kt").readText()
    private val manifest = File("src/main/AndroidManifest.xml").readText()

    @Test
    fun aNewAlarmStartsANewWalkBeforeTheScreenOpens() {
        val start = service.indexOf("progress.reset()")
        assertTrue(start > 0)
        assertTrue("reset before the notification opens the screen", start < service.indexOf("startForeground(NOTIFICATION_ID"))
    }

    @Test
    fun countingStartsOnlyForTheStepsLock() {
        assertTrue(service.contains("AlarmLocks.current(this, type) as? AlarmLock.Steps ?: return"))
        assertTrue(service.contains("progress.fail()"))
    }

    @Test
    fun countingStopsWhenTheAlarmIsDismissedOrSnoozed() {
        // So snoozing restarts the walk, and the sensor is never left on.
        assertEquals(2, Regex("""stopStepCounting\(\)\s*\n\s*handler\.removeCallbacksAndMessages""").findAll(service).count())
    }

    @Test
    fun reachingTheGoalSilencesTheAlarmAndStopsItShortlyAfter() {
        val reached = service.substringAfter("private fun onStepsCounted")
        assertTrue(reached.contains("progress.reach()"))
        assertTrue(reached.contains("appSoundPlayer.stop()"))
        assertTrue(reached.contains("handler.postDelayed({ stopSelf() }"))
    }

    @Test
    fun theManifestAsksForPhysicalActivityAndDoesNotRequireAStepSensor() {
        assertTrue(manifest.contains("android.permission.ACTIVITY_RECOGNITION"))
        assertTrue(Regex("""android.hardware.sensor.stepcounter"\s+android:required="false"""").containsMatchIn(manifest))
        assertTrue(Regex("""android.hardware.sensor.stepdetector"\s+android:required="false"""").containsMatchIn(manifest))
    }
}
