package org.rafee_m.photo.core.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.os.Build
import androidx.annotation.RequiresApi
import org.rafee_m.photo.core.dedup.DedupParameters
import org.rafee_m.photo.core.dedup.GreyImage
import java.io.File
import java.io.IOException

/**
 * Decodes a photo for the deduplicator: as shown (EXIF turn applied), in grey, with a power-of-two sample that keeps
 * the long side at or above [DedupParameters.DECODE_SIDE] (a JPEG then decodes at up to 1/8 scale natively).
 */
internal object GreyDecoder {
    private const val RED = 299
    private const val GREEN = 587
    private const val BLUE = 114
    private const val LUMA_SCALE = 1000
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val CHANNEL = 0xFF
    private const val QUARTER = 90
    private const val HALF = 180
    private const val THREE_QUARTERS = 270

    /**
     * The photo in grey; [Decoded.Unreadable] when it is no picture the system can decode (malformed, unsupported),
     * [Decoded.Failed] when decoding failed this time only (out of memory, a read error) and may work next time.
     */
    // DecodeException exists from Android 9: a catch clause naming it would not load on Android 8.
    @Suppress("InstanceOfCheckForException")
    fun decode(path: String): Decoded = try {
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeTurned(path) else decodeLegacy(path)
        bitmap?.let { Decoded.Image(grey(it).also { _ -> it.recycle() }) } ?: Decoded.Unreadable
    } catch (error: IOException) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && error is ImageDecoder.DecodeException) {
            Decoded.Unreadable
        } else {
            Decoded.Failed
        }
    } catch (_: RuntimeException) {
        Decoded.Unreadable // decoder errors are unchecked
    } catch (_: OutOfMemoryError) {
        Decoded.Failed
    }

    /** The largest power of two that keeps the long side at or above the decode side. */
    fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (maxOf(width, height) / (sample * 2) >= DedupParameters.DECODE_SIDE) sample *= 2
        return sample
    }

    /** Android 9+: the decoder applies the EXIF turn itself. */
    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeTurned(path: String): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(path))) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height))
        }

    /** Android 8: bounds, a sampled decode, then the EXIF turn applied by hand. */
    private fun decodeLegacy(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val bitmap = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
            BitmapFactory.decodeFile(path, options)
        } else {
            null
        }
        return bitmap?.let { turned(it, degrees(path)) }
    }

    private fun degrees(path: String): Int {
        val orientation = ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0)
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> QUARTER
            ExifInterface.ORIENTATION_ROTATE_180 -> HALF
            ExifInterface.ORIENTATION_ROTATE_270 -> THREE_QUARTERS
            else -> 0
        }
    }

    private fun turned(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val turn = Matrix().apply { setRotate(degrees.toFloat()) }
        val result = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, turn, true)
        if (result !== bitmap) bitmap.recycle()
        return result
    }

    /** Luma, 0..255 ((299 R + 587 G + 114 B) / 1000), row by row. */
    private fun grey(bitmap: Bitmap): GreyImage {
        val w = bitmap.width
        val h = bitmap.height
        val row = IntArray(w)
        val pixels = ByteArray(w * h)
        for (y in 0 until h) {
            bitmap.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w) {
                val c = row[x]
                val r = c shr RED_SHIFT and CHANNEL
                val g = c shr GREEN_SHIFT and CHANNEL
                val b = c and CHANNEL
                pixels[y * w + x] = ((RED * r + GREEN * g + BLUE * b) / LUMA_SCALE).toByte()
            }
        }
        return GreyImage(w, h, pixels)
    }
}
