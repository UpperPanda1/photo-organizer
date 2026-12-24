package org.rafee_m.photo.core.data

import android.content.Context
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.batch.PhotoTime
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.session.MediaType
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** Reads the MediaStore index, the folders and, when asked, the photos' EXIF. */
class AndroidRenameLibrary(context: Context) : RenameLibrary {
    private val listing = DedupListing(context.applicationContext.contentResolver)

    override suspend fun photos(sources: List<String>, mediaTypes: Set<MediaType>): List<RenameFile> =
        withContext(Dispatchers.IO) {
            listing.list(DedupScope(sources, mediaTypes, includeHidden = false)).map { it.toRenameFile() }
        }

    override suspend fun namesAround(files: List<RenameFile>): Map<String, List<String>> = withContext(Dispatchers.IO) {
        files.mapTo(LinkedHashSet()) { it.folder }.associateWith { folder ->
            // A folder is in the way of a photo only when it is called like one.
            File(folder).listFiles().orEmpty()
                .filter { mediaTypeOf(it.name) != null || !it.isDirectory }
                .map { it.name }
        }
    }

    override suspend fun withCameraData(files: List<RenameFile>): List<RenameFile> = coroutineScope {
        val reading = Dispatchers.IO.limitedParallelism(MAX_READERS)
        files.chunked(FILES_PER_JOB).map { part -> async(reading) { part.map(::withCameraData) } }.awaitAll().flatten()
    }

    private fun withCameraData(file: RenameFile): RenameFile {
        val exif = exifOf(file.path) ?: return file
        val clock = exif.clock()
        return file.copy(
            takenTime = clock?.toPhotoTime() ?: file.takenTime,
            // The index knows the time zone in some cases; here it can only be the phone's.
            takenMillis = file.takenMillis ?: clock?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli(),
            camera = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim()?.ifEmpty { null } ?: file.camera,
        )
    }

    override fun phoneTime(millis: Long): PhotoTime =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()).toPhotoTime()

    private companion object {
        /** `project.md` §5.6 rule 4. */
        const val MAX_READERS = 4
        const val FILES_PER_JOB = 16
    }
}

/** Width and height as shown; the index has them as stored. */
private fun MediaFile.toRenameFile(): RenameFile {
    val lying = orientation == QUARTER_TURN || orientation == THREE_QUARTER_TURN
    return RenameFile(
        path = path,
        sizeBytes = sizeBytes,
        modifiedMillis = modifiedMillis,
        takenMillis = dateTaken,
        width = (if (lying) height else width).takeIf { it > 0 },
        height = (if (lying) width else height).takeIf { it > 0 },
    )
}

/**
 * Null when the file cannot be read or has a malformed EXIF block, which Android 8–9 may report with a runtime
 * exception. From a stream: the constructor for paths asks MediaStore about transcoding first (Android 12+).
 */
private fun exifOf(path: String): ExifInterface? = try {
    FileInputStream(path).use { ExifInterface(it) }
} catch (_: IOException) {
    null
} catch (_: RuntimeException) {
    null
}

/** When the photo was taken by the camera's clock; null when it does not say, or not a real date (all zeros). */
private fun ExifInterface.clock(): LocalDateTime? {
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

private fun LocalDateTime.toPhotoTime() =
    PhotoTime(year, monthValue, dayOfMonth, hour, minute, second, nano / NANOS_PER_MILLI)

/** Strict: 30 February is no date. */
private val ExifDate = DateTimeFormatter.ofPattern("uuuu:MM:dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)
private const val NANO_DIGITS = 9
private const val NANOS_PER_MILLI = 1_000_000
private const val QUARTER_TURN = 90
private const val THREE_QUARTER_TURN = 270
