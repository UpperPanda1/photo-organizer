package org.rafee_m.photo.core.data

import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import java.io.FileInputStream
import java.io.IOException
import java.time.DateTimeException
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** `project.md` §5.6 rule 4. */
private const val MAX_READERS = 4
private const val FILES_PER_JOB = 16

/** [read] for each, a few at a time and off the main thread, in the same order. Stops between two files. */
internal suspend fun <T, R> List<T>.mapReadingFiles(read: (T) -> R): List<R> = coroutineScope {
    val reading = Dispatchers.IO.limitedParallelism(MAX_READERS)
    chunked(FILES_PER_JOB).map { part ->
        async(reading) {
            part.map {
                ensureActive()
                read(it)
            }
        }
    }.awaitAll().flatten()
}

/**
 * Null when the file cannot be read or has a malformed EXIF block, which Android 8–9 may report with a runtime
 * exception. From a stream: the constructor for paths asks MediaStore about transcoding first (Android 12+).
 */
internal fun exifOf(path: String): ExifInterface? = try {
    FileInputStream(path).use { ExifInterface(it) }
} catch (_: IOException) {
    null
} catch (_: RuntimeException) {
    null
}

/** When the photo was taken by the camera's clock; null when it does not say, or not a real date (all zeros). */
internal fun ExifInterface.clock(): LocalDateTime? {
    val text = getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: return null
    return try {
        LocalDateTime.parse(text.trim(), ExifDate).plusNanos(subSecondNanos())
    } catch (_: DateTimeException) {
        null
    }
}

/** "07" is 7 hundredths: digits after the point, however many the camera writes. */
private fun ExifInterface.subSecondNanos(): Long {
    val digits = getAttribute(ExifInterface.TAG_SUBSEC_TIME_ORIGINAL).orEmpty().trim().takeWhile { it in '0'..'9' }
    return digits.take(NANO_DIGITS).padEnd(NANO_DIGITS, '0').toLong()
}

/** The instant this clock time means where the phone is: the photo names no time zone, or the index would know it. */
internal fun LocalDateTime.inPhoneZone(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

/** Strict: 30 February is no date. */
private val ExifDate = DateTimeFormatter.ofPattern("uuuu:MM:dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)
private const val NANO_DIGITS = 9
