package org.rafee_m.photo

import android.media.ExifInterface
import java.io.File

/** Makes this a small JPEG with [tags] in it. */
internal fun File.writeJpegWithExif(vararg tags: Pair<String, String>): File = apply {
    writeBytes(SmallJpeg.chunked(2).map { it.toInt(16).toByte() }.toByteArray())
    ExifInterface(path).apply {
        tags.forEach { (tag, value) -> setAttribute(tag, value) }
        saveAttributes()
    }
}

/** A grey picture of 8 × 16 pixels. */
private val SmallJpeg = "ffd8ffe000104a46494600010100000100010000ffdb004300" + "ff".repeat(64) +
    "ffc0000b080010000801011100ffc4001500010100000000000000000000000000000002" +
    "ffc40014100100000000000000000000000000000000ffda0008010100003f00a1ffd9"

/** What a phone writes into a photo taken in Oslo and turned by a quarter. */
internal val PlaceDateAndCamera = arrayOf(
    ExifInterface.TAG_GPS_LATITUDE to "59/1,54/1,40/1",
    ExifInterface.TAG_GPS_LATITUDE_REF to "N",
    ExifInterface.TAG_GPS_LONGITUDE to "10/1,45/1,8/1",
    ExifInterface.TAG_GPS_LONGITUDE_REF to "E",
    ExifInterface.TAG_DATETIME_ORIGINAL to "2025:02:20 14:15:03",
    ExifInterface.TAG_MODEL to "Test Camera",
    ExifInterface.TAG_ARTIST to "Somebody",
    ExifInterface.TAG_ORIENTATION to "6",
)
