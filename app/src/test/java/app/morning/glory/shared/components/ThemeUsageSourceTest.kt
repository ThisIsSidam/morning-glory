package app.morning.glory.shared.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guards (a JVM test cannot render Compose): they pin the look of the settings tiles
 * and keep colours coming from the theme instead of being hard-coded.
 */
class ThemeUsageSourceTest {

    private val root = File("src/main/java/app/morning/glory")

    private fun kotlinFiles(vararg dirs: String): List<File> =
        dirs.flatMap { File(root, it).walkTopDown().filter { f -> f.extension == "kt" }.toList() }

    @Test
    fun settingsRow_isNotAListItem() {
        // Material3 ListItem top-aligns its leading and trailing content once there are two lines
        // of text, which made rows with a two-line subtitle look different from the rest.
        val source = File(root, "shared/components/SettingsRow.kt").readText()
        assertTrue("SettingsRow must centre its content itself", !source.contains("ListItem("))
        assertTrue(source.contains("Alignment.CenterVertically"))
    }

    @Test
    fun settingsRowText_hasEvenUntrimmedLineBoxes() {
        // With the default trimming the subtitle's first line touched the title while its wrapped
        // lines kept their leading; untrimmed equal line boxes keep the spacing even.
        val source = File(root, "shared/components/SettingsRow.kt").readText()
        assertTrue(source.contains("LineHeightStyle.Trim.None"))
        assertTrue(source.contains("RowTitleStyle") && source.contains("RowSubtitleStyle"))
    }

    @Test
    fun tilesUseTheSurfaceContainerRoles_notAFadedSurfaceVariant() {
        val offenders = kotlinFiles("shared", "ui")
            .filter { it.readText().contains("surfaceVariant.copy(alpha = 0.5f)") }
            .map { it.name }
        assertEquals("tiles and buttons must use surfaceContainer / secondaryContainer", emptyList<String>(), offenders)
    }

    @Test
    fun onboardingAndSettingsDeclareNoColours() {
        val hardcoded = Regex("""Color\(\s*0x|Color\.(White|Black|Red|Green|Blue|Gray|Yellow|Cyan|Magenta)\b|colorResource|R\.color\.""")
        val offenders = (kotlinFiles("ui/onboarding") + listOf(
            File(root, "shared/components/SettingsRow.kt"),
            File(root, "shared/components/SettingsSection.kt"),
            File(root, "shared/components/PermissionStatus.kt"),
            File(root, "ui/home/SettingsView.kt")
        )).filter { hardcoded.containsMatchIn(it.readText()) }.map { it.name }
        assertEquals("take colours from MaterialTheme.colorScheme", emptyList<String>(), offenders)
    }

    @Test
    fun alarmScreenFlowerClockAndLogoDeclareNoColours() {
        // The generated fallback scheme in ui/theme/Color.kt is the only place with colour literals.
        val hardcoded = Regex("""Color\(\s*0x|Color\.(White|Black|Red|Green|Blue|Gray|Yellow|Cyan|Magenta)\b|colorResource|R\.color\.""")
        val offenders = kotlinFiles("ui/alarm", "core/alarmscreen", "shared/flower", "shared/clock", "shared/logo") +
                listOf(
                    "ui/home/AlarmScreenSettingsView.kt",
                    "ui/home/DismissLockView.kt",
                    "ui/home/SettingsPageParts.kt",
                    "ui/home/components/QRCodeManager.kt",
                    "ui/home/components/sheets/MeasureStepsSheet.kt"
                ).map { File(root, it) }.filter { it.exists() }
        val names = offenders.filter { hardcoded.containsMatchIn(it.readText()) }.map { it.name }
        assertEquals("take colours from MaterialTheme.colorScheme", emptyList<String>(), names)
    }

    @Test
    fun onlyTheFallbackSchemeHasColourLiterals() {
        val literal = Regex("""Color\(\s*0x""")
        val offenders = kotlinFiles("ui", "shared", "core")
            .filter { literal.containsMatchIn(it.readText()) }.map { it.name }
        assertEquals(listOf("Color.kt"), offenders)
    }

    @Test
    fun errorColoursComeFromTheThemeAndAreUsedInTheirPairs() {
        // On an errorContainer surface the content is onErrorContainer, never the plain error colour (and
        // plain error is for text or icons on the normal surface, with onError on top of it).
        val plainError = Regex("""(colorScheme|colors)\.error\b(?!Container)""")
        val offenders = kotlinFiles("ui", "shared")
            .filter { it.readText().contains("errorContainer") }
            .filter { plainError.containsMatchIn(it.readText()) }.map { it.name }
        assertEquals("use onErrorContainer on an errorContainer surface", emptyList<String>(), offenders)
    }

    @Test
    fun scannerKotlinDeclaresNoColours() {
        val hardcoded = Regex("""Color\(\s*0x|Color\.(White|Black|Red|Green|Blue|Gray|Yellow|Cyan|Magenta)\b|colorResource|R\.color\.|@color/""")
        val offenders = kotlinFiles("ui/qr_scanner")
            .filter { hardcoded.containsMatchIn(it.readText()) }.map { it.name }
        assertEquals("the scanner takes colours from MaterialTheme.colorScheme", emptyList<String>(), offenders)
    }

    @Test
    fun scannerScreenUsesThemeRoles() {
        val source = File(root, "ui/qr_scanner/ScannerScreen.kt").readText()
        assertTrue(source.contains("MaterialTheme.colorScheme"))
    }

    @Test
    fun scannerLayoutsDeclareNoColours() {
        val layouts = File("src/main/res/layout").listFiles { f -> f.extension == "xml" }.orEmpty()
            .filter { it.readText().contains("zxing") }
        assertTrue("expected the zxing scanner layouts", layouts.isNotEmpty())
        val offenders = layouts.filter { it.readText().contains("@color/") }.map { it.name }
        assertEquals("the scanner takes colours from MaterialTheme.colorScheme", emptyList<String>(), offenders)
    }
}
