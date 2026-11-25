package app.morning.glory.core.alarmscreen

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The import runs on Android's decoder, which a JVM test cannot call, so these guard the mistakes
 * already made with it once (found on a real phone: every import failed).
 */
class AlarmImageStoreSourceTest {

    private val source = File("src/main/java/app/morning/glory/core/alarmscreen/AlarmImageStore.kt").readText()

    @Test
    fun boundsDecodeResultIsNotUsedAsASuccessCheck() {
        // decodeStream returns null when inJustDecodeBounds is set, whatever the picture is.
        val boundsResultChecked = Regex("""decodeStream\(\s*it\s*,\s*null\s*,\s*bounds\s*\)\s*\}\s*\?:""")
        assertFalse(boundsResultChecked.containsMatchIn(source))
        assertTrue(source.contains("bounds.outWidth"))
    }

    @Test
    fun aFailedImportCleansUpAfterItself() {
        assertTrue(source.contains("temp.delete()"))
        assertTrue(source.contains("catch (e: OutOfMemoryError)"))
    }

    @Test
    fun theImageIsStoredPrivatelyAsOneFile() {
        assertTrue(source.contains("context.filesDir"))
        assertTrue(source.contains("alarm_background.jpg"))
    }
}
