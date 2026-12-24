package org.rafee_m.photo

import android.media.ExifInterface
import java.io.File

/** Makes this the smallest file Android's `ExifInterface` takes for a JPEG, with [tags] in it. */
internal fun File.writeJpegWithExif(vararg tags: Pair<String, String>): File = apply {
    writeBytes(intArrayOf(0xFF, 0xD8, 0xFF, 0xDA, 0, 2, 0xFF, 0xD9).map { it.toByte() }.toByteArray())
    ExifInterface(path).apply {
        tags.forEach { (tag, value) -> setAttribute(tag, value) }
        saveAttributes()
    }
}
