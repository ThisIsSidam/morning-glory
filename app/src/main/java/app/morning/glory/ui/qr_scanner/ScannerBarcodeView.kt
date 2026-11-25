package app.morning.glory.ui.qr_scanner

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import com.journeyapps.barcodescanner.BarcodeView

/**
 * zxing's camera view, decoding only the square from [scanFrameFor], which is also the cutout the
 * Compose overlay draws, so a code is read exactly when it sits inside the cutout.
 */
class ScannerBarcodeView(context: Context, attrs: AttributeSet?) : BarcodeView(context, attrs) {

    override fun calculateFramingRect(container: Rect, surface: Rect): Rect {
        val frame = scanFrameFor(container.width(), container.height())
        val rect = Rect(
            container.left + frame.left,
            container.top + frame.top,
            container.left + frame.right,
            container.top + frame.bottom
        )
        // Keep the decoded area on the picture, as zxing's own version does.
        rect.intersect(surface)
        return rect
    }
}
