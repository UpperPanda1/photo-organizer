package org.rafee_m.photo.core.data

import android.content.Context
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.batch.PhotoTime
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.session.MediaType
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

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

    override suspend fun withCameraData(files: List<RenameFile>): List<RenameFile> =
        files.mapReadingFiles(::withCameraData)

    private fun withCameraData(file: RenameFile): RenameFile {
        val exif = exifOf(file.path) ?: return file
        val clock = exif.clock()
        return file.copy(
            takenTime = clock?.toPhotoTime() ?: file.takenTime,
            takenMillis = file.takenMillis ?: clock?.inPhoneZone(),
            camera = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim()?.ifEmpty { null } ?: file.camera,
        )
    }

    override suspend fun asStored(files: List<RenameFile>): List<RenameFile> = withContext(Dispatchers.IO) {
        files.mapNotNull { file ->
            ensureActive()
            val state = fileState(file.path)
            when {
                state == null -> null
                state.matches(file.sizeBytes, file.modifiedMillis) -> file
                else -> file.copy(
                    sizeBytes = state.sizeBytes,
                    modifiedMillis = state.modifiedMillis,
                    takenTime = null,
                    camera = null,
                )
            }
        }
    }

    override fun phoneTime(millis: Long): PhotoTime =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()).toPhotoTime()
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

private fun LocalDateTime.toPhotoTime() =
    PhotoTime(year, monthValue, dayOfMonth, hour, minute, second, nano / NANOS_PER_MILLI)

private const val NANOS_PER_MILLI = 1_000_000
private const val QUARTER_TURN = 90
private const val THREE_QUARTER_TURN = 270
