package app.morning.glory.ui.qr_scanner

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guards (a JVM test cannot run the permission flow): the scanner may only be opened
 * through the helper that asks for the camera first, so the screen never opens to a "permission
 * not allowed" state.
 */
class QrScanLaunchSourceTest {

    private val root = File("src/main/java/app/morning/glory")

    // The helper is called with a trailing lambda, so accept `(` or `{` after the name.
    private val usesHelper = Regex("""rememberQrScanLauncher\s*[({]""")

    private val callSites = listOf("ui/alarm/AlarmScreen.kt", "ui/home/components/sheets/QRCodeManagerSheet.kt")

    @Test
    fun callSitesLaunchOnlyThroughTheHelper() {
        val offenders = callSites.filter {
            val s = File(root, it).readText()
            s.contains("ScanContract") || s.contains("ScanOptions") || !usesHelper.containsMatchIn(s)
        }
        assertEquals("use rememberQrScanLauncher, not ScanContract directly", emptyList<String>(), offenders)
    }

    @Test
    fun helperChecksTheCameraBeforeLaunchingTheScanner() {
        val s = File(root, "ui/qr_scanner/QrScanLauncher.kt").readText()
        assertTrue(s.contains("Manifest.permission.CAMERA"))
        assertTrue(s.contains("PermissionOutcome.needsSettings"))
        assertTrue(s.contains("ScanContract"))
        assertTrue(
            "the CAMERA check must come before the scanner launch",
            s.indexOf("Manifest.permission.CAMERA") < s.indexOf("scanLauncher.launch(")
        )
    }

    @Test
    fun ignoresTapsWhileARequestIsInFlight() {
        // A second permission request before the first dialog is up comes back at once as a fake
        // denial, which would show the Settings dialog and swallow the user's real "Allow".
        val s = File(root, "ui/qr_scanner/QrScanLauncher.kt").readText()
        assertTrue("taps must be ignored while a request is in flight", s.contains("if (requestInFlight)"))
        assertTrue(
            "the flag must be cleared by both result callbacks",
            Regex("""requestInFlight = false""").findAll(s).count() >= 2
        )
    }

    @Test
    fun theSheetMessageMatchesWhatTheDecoderReads() {
        // The bottom sheet tells the user they can scan any QR code or barcode. That is only true
        // while no format filter is set (zxing then tries QR, Data Matrix, Aztec, PDF417, MaxiCode
        // and all the 1D barcodes), so changing the filter means changing the copy.
        val helper = File(root, "ui/qr_scanner/QrScanLauncher.kt").readText()
        assertTrue(helper.contains("setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)"))
        val strings = File("src/main/res/values/strings.xml").readText()
        assertTrue(strings.contains("""name="scanner_sheet_title">Scan any QR code or barcode"""))
        // Only the plain "QR code or barcode"; no list of technical formats.
        assertTrue(!strings.contains("scanner_sheet_formats"))
        assertTrue(!strings.contains("Data Matrix"))
    }
}
