package app.morning.glory.ui.qr_scanner

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.LayoutInflater
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.viewinterop.AndroidView
import app.morning.glory.R
import app.morning.glory.ui.theme.MorningGloryTheme
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.CaptureManager
import com.journeyapps.barcodescanner.DecoratedBarcodeView

/**
 * Scans a code and returns it to the `ScanContract` that launched it. zxing's [CaptureManager]
 * does the decoding; the screen around the camera is [ScannerScreen]. The camera permission is
 * asked for before this opens (see `rememberQrScanLauncher`).
 */
class ScannerActivity : ComponentActivity(), DecoratedBarcodeView.TorchListener {

    private lateinit var capture: CaptureManager
    private lateinit var barcodeView: DecoratedBarcodeView

    // Only ever set from the torch callbacks, so the button never claims the light is on when it is not.
    private var torchOn by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Dark bars with light icons over the dark scrim and camera, whatever the app theme is.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        barcodeView = LayoutInflater.from(this)
            .inflate(R.layout.capture_layout, null) as DecoratedBarcodeView
        barcodeView.setTorchListener(this)

        capture = object : CaptureManager(this, barcodeView) {
            override fun returnResult(result: BarcodeResult) {
                window.decorView.performHapticFeedback(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
                        HapticFeedbackConstants.CONFIRM
                    else HapticFeedbackConstants.VIRTUAL_KEY
                )
                super.returnResult(result)
            }
        }
        capture.initializeFromIntent(intent, savedInstanceState)
        capture.decode()

        setContent {
            MorningGloryTheme {
                ScannerScreen(
                    camera = { AndroidView(factory = { barcodeView }) },
                    hasFlash = packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH),
                    torchOn = torchOn,
                    onToggleTorch = {
                        if (torchOn) barcodeView.setTorchOff() else barcodeView.setTorchOn()
                    },
                    onClose = { finish() }
                )
            }
        }
    }

    override fun onTorchOn() {
        torchOn = true
    }

    override fun onTorchOff() {
        torchOn = false
    }

    override fun onResume() {
        super.onResume()
        capture.onResume()
    }

    override fun onPause() {
        super.onPause()
        capture.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        capture.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        capture.onSaveInstanceState(outState)
    }

    // zxing's CaptureManager still asks for the camera through the framework callback.
    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        capture.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return barcodeView.onKeyDown(keyCode, event) || super.onKeyDown(keyCode, event)
    }
}
