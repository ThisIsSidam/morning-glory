package app.morning.glory.ui.qr_scanner

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class ScannerActivitySourceTest {

    @Test
    fun systemBarsAreDarkOverTheCamera() {
        // The default edge-to-edge style follows the app theme, so in light mode the status bar
        // icons turn dark on top of the dark scrim and the camera picture.
        val s = File("src/main/java/app/morning/glory/ui/qr_scanner/ScannerActivity.kt").readText()
        assertTrue(s.contains("SystemBarStyle.dark("))
    }
}
