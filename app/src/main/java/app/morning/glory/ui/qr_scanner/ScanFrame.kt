package app.morning.glory.ui.qr_scanner

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The square the scanner shows and decodes, in pixels of its container. The Compose overlay draws
 * it and [ScannerBarcodeView] uses it as zxing's framing rect, so what is shown is what is scanned.
 */
data class ScanFrame(val left: Int, val top: Int, val size: Int) {
    val right: Int get() = left + size
    val bottom: Int get() = top + size
}

private const val WIDTH_SHARE = 0.74f
private const val MAX_HEIGHT_SHARE = 0.40f
private const val TOP_SHARE = 0.12f

/** A centred square in the upper part of the container, limited by width and by height. */
fun scanFrameFor(containerWidth: Int, containerHeight: Int): ScanFrame {
    val size = min(containerWidth * WIDTH_SHARE, containerHeight * MAX_HEIGHT_SHARE).roundToInt()
    return ScanFrame(
        left = (containerWidth - size) / 2,
        top = (containerHeight * TOP_SHARE).roundToInt(),
        size = size
    )
}
