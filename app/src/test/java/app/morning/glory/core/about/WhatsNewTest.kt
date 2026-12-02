package app.morning.glory.core.about

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewTest {

    @Test
    fun notesDescribeTheVersionBeingBuilt() {
        // Forgetting to rewrite the notes when the version moves would show last release's changes.
        val gradle = File("build.gradle.kts").readText()
        val versionName = Regex("""versionName\s*=\s*"([^"]+)"""").find(gradle)!!.groupValues[1]
        assertTrue(
            "versionName $versionName must start with WhatsNew.VERSION ${WhatsNew.VERSION}; update the notes",
            versionName.startsWith(WhatsNew.VERSION)
        )
    }

    @Test
    fun everyChangeHasATitleAndADetail() {
        assertTrue(WhatsNew.changes.isNotEmpty())
        WhatsNew.changes.forEach {
            assertTrue("title of $it", it.title.isNotBlank())
            assertTrue("detail of ${it.title}", it.detail.isNotBlank())
        }
    }

    @Test
    fun theNewLookComesFirst_andDetailsStayOneShortLine() {
        assertEquals(
            listOf("A new look", "Walk to dismiss", "Your own alarm screen", "Remove the default ringtone"),
            WhatsNew.changes.map { it.title }
        )
        WhatsNew.changes.forEach {
            assertTrue("${it.title}: keep the detail short", it.detail.length <= 70)
        }
    }

    @Test
    fun titlesAreDistinct() {
        val titles = WhatsNew.changes.map { it.title }
        assertEquals(titles.distinct(), titles)
    }

    @Test
    fun settingsOffersTheSheet_andItsColoursComeFromTheTheme() {
        val root = File("src/main/java/app/morning/glory")
        val settings = File(root, "ui/home/SettingsView.kt").readText()
        assertTrue(settings.contains("SettingsSheet.WhatsNewSheet -> WhatsNewSheetBody()"))
        assertTrue(settings.contains("title = \"What's new\""))
        val sheet = File(root, "ui/home/components/sheets/WhatsNewSheetBody.kt").readText()
        assertTrue(sheet.contains("MaterialTheme.colorScheme"))
        assertTrue(!Regex("""Color\(\s*0x|Color\.(White|Black|Red|Green|Blue|Gray)\b""").containsMatchIn(sheet))
    }
}
