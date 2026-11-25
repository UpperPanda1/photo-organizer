package org.rafee_m.photo.feature.organizer

import android.content.ContentResolver
import android.content.ContentUris
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.os.Build
import android.os.CancellationSignal
import android.provider.MediaStore
import android.util.Size
import coil3.size.Scale
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/*
 * Small previews that cost a small read instead of decoding the whole photo, and never write anything: the app
 * stores no thumbnails, and these paths never ask the system to make one.
 */

/**
 * Android 8–9: the thumbnail MediaStore has already stored for [entry] (gallery apps make them), decoded near [size];
 * null when there is none. Only reads: the platform's own `getThumbnail` would create files under `DCIM/.thumbnails`
 * from this app's process and decode the whole photo when none is stored. Stored photo thumbnails are not turned
 * (Android 9's `ThumbnailUtils` ignores orientation), so the photo's orientation is applied here.
 */
@Suppress("DEPRECATION") // The thumbnail tables are the documented way on Android 8–9 (deprecated from Android 10).
internal fun storedThumbnail(
    resolver: ContentResolver,
    entry: MediaStoreEntry,
    size: Size,
    signal: CancellationSignal,
): Bitmap? {
    val (table, idColumn) = if (entry.isVideo) {
        MediaStore.Video.Thumbnails.EXTERNAL_CONTENT_URI to MediaStore.Video.Thumbnails.VIDEO_ID
    } else {
        MediaStore.Images.Thumbnails.EXTERNAL_CONTENT_URI to MediaStore.Images.Thumbnails.IMAGE_ID
    }
    val selection = "$idColumn = ? AND ${MediaStore.Images.Thumbnails.KIND} = ?"
    val args = arrayOf(ContentUris.parseId(entry.uri).toString(), MediaStore.Images.Thumbnails.MINI_KIND.toString())
    val path = resolver.query(table, arrayOf(MediaStore.MediaColumns.DATA), selection, args, null, signal)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }
    return path
        ?.let { decodeNear(size) { options -> BitmapFactory.decodeFile(it, options) } }
        ?.rotated(entry.orientationDegrees)
}

/**
 * The thumbnail a camera puts inside a JPEG (or DNG; HEIC from Android 9) file's EXIF block, turned as the photo is;
 * null when there is none, it would be enlarged more than [MAX_ENLARGEMENT] times to [size] as [scale] draws it
 * (blurred), or its shape differs from the photo's (an editor cropped the photo and left the old thumbnail, or the
 * camera padded it with bars). Reads only the start of the file.
 */
internal fun embeddedThumbnail(path: String, size: Size, scale: Scale): Bitmap? {
    val exif = exifThumbnail(path) ?: return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(exif.bytes, 0, exif.bytes.size, bounds)
    val usable = bounds.outWidth > 0 && bounds.outHeight > 0 &&
        exif.matchesPhoto(bounds.outWidth, bounds.outHeight) &&
        exif.enlargement(bounds.outWidth, bounds.outHeight, size, scale) <= MAX_ENLARGEMENT
    return if (usable) {
        BitmapFactory.decodeByteArray(exif.bytes, 0, exif.bytes.size)?.oriented(exif.orientation)
    } else {
        null
    }
}

/** An EXIF thumbnail's JPEG bytes, the photo's EXIF orientation and its pixel size as stored (0 when unknown). */
private class ExifThumbnail(val bytes: ByteArray, val orientation: Int, val photoWidth: Int, val photoHeight: Int) {
    /** The thumbnail ([width] × [height], as stored) has the photo's shape, or the photo's size is unknown. */
    fun matchesPhoto(width: Int, height: Int): Boolean {
        if (photoWidth <= 0 || photoHeight <= 0) return true
        val photo = photoWidth / photoHeight.toFloat()
        return abs(width / height.toFloat() - photo) <= photo * SHAPE_TOLERANCE
    }

    /**
     * How many times the thumbnail ([width] × [height], as stored) is enlarged when turned and drawn at [size]:
     * filling (cropped tiles) by the larger factor, fitting by the smaller.
     */
    fun enlargement(width: Int, height: Int, size: Size, scale: Scale): Float {
        val turned = orientation in TurnedOrientations
        val (shownWidth, shownHeight) = if (turned) height to width else width to height
        val widthFactor = size.width / shownWidth.toFloat()
        val heightFactor = size.height / shownHeight.toFloat()
        return if (scale == Scale.FILL) max(widthFactor, heightFactor) else min(widthFactor, heightFactor)
    }
}

/**
 * The EXIF thumbnail, or null when the file type has none here, the file has none, or it cannot be read (also a
 * malformed EXIF block, which Android 8–9 may report with a runtime exception). From a stream, not the path: on
 * Android 12+ the path (and file descriptor) constructors first ask MediaStore whether the file must be transcoded
 * (`FileUtils.convertToModernFd`), an extra call per photo. The bytes are read at the place EXIF names, from the same
 * open file.
 */
private fun exifThumbnail(path: String): ExifThumbnail? {
    val extension = path.substringAfterLast('.', missingDelimiterValue = "").lowercase()
    val readable = extension in ExifThumbnailExtensions &&
        (extension !in HeifExtensions || Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
    if (!readable) return null
    return try {
        FileInputStream(path).use { stream ->
            val exif = ExifInterface(stream)
            val range = exif.thumbnailRange?.takeIf { it[1] in 1..MAX_THUMBNAIL_BYTES }
            val bytes = range?.let { (offset, length) -> stream.readAt(offset, length.toInt()) }
            bytes?.let {
                ExifThumbnail(
                    bytes = it,
                    orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL),
                    photoWidth = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0),
                    photoHeight = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0),
                )
            }
        }
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null
    }
}

/** [length] bytes from [offset] of this file, or null when it ends first (a damaged file). */
private fun FileInputStream.readAt(offset: Long, length: Int): ByteArray? {
    val buffer = ByteBuffer.allocate(length)
    channel.position(offset)
    while (buffer.hasRemaining() && channel.read(buffer) > 0) Unit
    return if (buffer.hasRemaining()) null else buffer.array()
}

/** Decodes with the largest power-of-two sampling that keeps both sides at least [size]'s. */
private fun decodeNear(size: Size, decode: (BitmapFactory.Options?) -> Bitmap?): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    decode(bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= size.width && bounds.outHeight / (sample * 2) >= size.height) sample *= 2
    return decode(BitmapFactory.Options().apply { inSampleSize = sample })
}

private fun Bitmap.rotated(degrees: Int): Bitmap =
    if (degrees % FULL_TURN == 0) this else transformed(Matrix().apply { setRotate(degrees.toFloat()) })

/** EXIF orientation applied (the same matrices image libraries use). */
private fun Bitmap.oriented(orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(HALF_TURN)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.apply { setRotate(HALF_TURN) }.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> matrix.apply { setRotate(QUARTER_TURN) }.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(QUARTER_TURN)
        ExifInterface.ORIENTATION_TRANSVERSE -> matrix.apply { setRotate(-QUARTER_TURN) }.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-QUARTER_TURN)
        else -> return this
    }
    return transformed(matrix)
}

private fun Bitmap.transformed(matrix: Matrix): Bitmap =
    Bitmap.createBitmap(this, 0, 0, width, height, matrix, true).also { if (it !== this) recycle() }

private val ExifThumbnailExtensions = setOf("jpg", "jpeg", "dng", "heic", "heif")
private val HeifExtensions = setOf("heic", "heif")
private val TurnedOrientations = setOf(
    ExifInterface.ORIENTATION_TRANSPOSE,
    ExifInterface.ORIENTATION_ROTATE_90,
    ExifInterface.ORIENTATION_TRANSVERSE,
    ExifInterface.ORIENTATION_ROTATE_270,
)
private const val FULL_TURN = 360

/**
 * How much an EXIF thumbnail may be enlarged: a camera's usual 160 × 120 one still serves a 48 dp tile on a 3× screen
 * (144 px, 1.2×), not the 84 dp review grid (about 2×).
 */
private const val MAX_ENLARGEMENT = 1.25f

/** How far (as a share of the photo's width-to-height ratio) the thumbnail's ratio may differ. */
private const val SHAPE_TOLERANCE = 0.05f

/** An EXIF block is at most 64 KB, so a real embedded thumbnail is smaller; anything larger is not trusted. */
private const val MAX_THUMBNAIL_BYTES = 65_535L
private const val HALF_TURN = 180f
private const val QUARTER_TURN = 90f
