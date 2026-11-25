package app.morning.glory.core.alarmscreen

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Keeps the user's custom alarm image: one JPEG copy in the app's private storage, no longer than
 * [ImageMath.MAX_EDGE] pixels on its long edge. The alarm therefore never depends on the original
 * photo (which may be moved or deleted) or on a storage permission, and it decodes quickly on a
 * locked phone. A failed import changes nothing: the previous image, if any, stays.
 */
object AlarmImageStore {
    private const val TAG = "AlarmImageStore"
    private const val FILE_NAME = "alarm_background.jpg"
    private const val TEMP_NAME = "alarm_background.tmp"
    private const val JPEG_QUALITY = 90

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun exists(context: Context): Boolean = file(context).let { it.isFile && it.length() > 0L }

    fun remove(context: Context) {
        file(context).delete()
    }

    /** Copies the picked picture in at screen size. Returns false, leaving everything as it was, if it cannot be read. */
    suspend fun import(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val temp = File(context.filesDir, TEMP_NAME)
        try {
            val resolver = context.contentResolver

            // A bounds-only decode always returns null and reports the size through the options, so
            // the stream being opened is what is checked here, not the decode's result.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val opened = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
                true
            } ?: false
            if (!opened || bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext false

            val options = BitmapFactory.Options().apply {
                inSampleSize = ImageMath.sampleSizeFor(bounds.outWidth, bounds.outHeight, ImageMath.MAX_EDGE)
            }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: return@withContext false

            val orientation = resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL

            val (width, height) = ImageMath.scaledSize(decoded.width, decoded.height, ImageMath.MAX_EDGE)
            val matrix = Matrix().apply {
                postScale(width.toFloat() / decoded.width, height.toFloat() / decoded.height)
                postRotate(ImageMath.exifRotationDegrees(orientation).toFloat())
            }
            val upright = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)

            FileOutputStream(temp).use { out ->
                if (!upright.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) return@withContext false
            }
            if (upright !== decoded) decoded.recycle()
            upright.recycle()

            val target = file(context)
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not import the alarm image", e)
            false
        } catch (e: OutOfMemoryError) {
            Log.w(TAG, "Alarm image too large to import", e)
            false
        } finally {
            temp.delete()
        }
    }

    /**
     * The saved image, or null if there is none or it cannot be read. With a [scale] below 1 the
     * picture is shrunk, which, drawn back at full size, looks blurred (used on Android 11 and
     * older, which have no real blur).
     */
    fun load(context: Context, scale: Float = 1f): ImageBitmap? {
        val file = file(context)
        if (!file.isFile) return null
        return try {
            val full = BitmapFactory.decodeFile(file.path) ?: return null
            val bitmap = if (scale < 1f) {
                val small = Bitmap.createScaledBitmap(
                    full,
                    (full.width * scale).toInt().coerceAtLeast(1),
                    (full.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                if (small !== full) full.recycle()
                small
            } else {
                full
            }
            bitmap.asImageBitmap()
        } catch (e: Exception) {
            Log.w(TAG, "Could not read the alarm image", e)
            null
        } catch (e: OutOfMemoryError) {
            Log.w(TAG, "Alarm image too large to load", e)
            null
        }
    }
}
