package org.rafee_m.photo.core.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.ExifInterface
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.CleanChoice
import org.rafee_m.photo.core.batch.metadata.CleanResult
import org.rafee_m.photo.core.batch.metadata.Findings
import org.rafee_m.photo.core.batch.metadata.Look
import org.rafee_m.photo.core.batch.metadata.MetadataCleaner
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.core.batch.metadata.NotCleanable
import org.rafee_m.photo.core.batch.metadata.PhotoBytes
import org.rafee_m.photo.core.batch.metadata.Piece
import org.rafee_m.photo.core.batch.metadata.Span
import org.rafee_m.photo.core.dedup.FileState
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest

/**
 * Photos on shared storage, with plain file access (needs all-files access). [forgetPictures] empties the app's picture
 * cache, which knows pictures by path. Another [cleaner], or no [context] (no scanner), exist for tests only.
 */
class AndroidMetadataFiles internal constructor(
    context: Context?,
    private val forgetPictures: () -> Unit,
    private val cleaner: (PhotoBytes, CleanChoice) -> CleanResult,
) : MetadataFiles {
    constructor(context: Context, forgetPictures: () -> Unit) : this(context, forgetPictures, MetadataCleaner::clean)

    private val app = context?.applicationContext

    override suspend fun look(files: List<RenameFile>): List<Look> = files.mapReadingFiles { file ->
        try {
            PhotoFile(File(file.path)).use(MetadataCleaner::look)
        } catch (_: IOException) {
            Look(Findings(), NotCleanable.DAMAGED)
        } catch (@Suppress("TooGenericExceptionCaught") _: RuntimeException) {
            Look(Findings(), NotCleanable.DAMAGED)
        }
    }

    override fun clean(job: CleanJob, choice: CleanChoice, keepDate: Boolean): CleanedFile {
        val source = File(job.file.path)
        val target = job.copy?.let(::File) ?: source
        val problem = problemWith(source, job.file) ?: problemWith(target, job)
        if (problem != null) return CleanedFile.Failed(problem)
        return try {
            Cleaning(source, target, choice, keepDate).run(cleaner)
        } catch (_: IOException) {
            CleanedFile.Failed(if (hasRoom(source, target)) CleanFailure.NOT_ALLOWED else CleanFailure.NO_SPACE)
        } catch (_: SecurityException) {
            CleanedFile.Failed(CleanFailure.NOT_ALLOWED)
        } catch (@Suppress("TooGenericExceptionCaught") _: RuntimeException) {
            // Android's own readers can throw anything at an odd file: that photo fails, the others go on.
            CleanedFile.Failed(CleanFailure.NOT_VERIFIED)
        }
    }

    private fun problemWith(source: File, listed: RenameFile): CleanFailure? {
        val state = fileState(source.path)
        return when {
            state == null -> if (storageGone(source)) CleanFailure.NO_STORAGE else CleanFailure.MISSING
            state.matches(listed.sizeBytes, listed.modifiedMillis) -> null
            else -> CleanFailure.CHANGED
        }
    }

    private fun problemWith(target: File, job: CleanJob): CleanFailure? {
        val folder = target.parentFile
        return when {
            job.copy != null && target.exists() -> CleanFailure.NAME_TAKEN
            storageGone(target) -> CleanFailure.NO_STORAGE
            folder == null || (!folder.isDirectory && !folder.mkdirs()) -> CleanFailure.NOT_ALLOWED
            !hasRoom(File(job.file.path), target) -> CleanFailure.NO_SPACE
            else -> null
        }
    }

    private fun hasRoom(source: File, target: File) = (target.parentFile?.usableSpace ?: 0) >= source.length()

    override fun announce(paths: Collection<String>) {
        if (paths.isNotEmpty()) forgetPictures()
        announceToGalleries(app, paths)
    }
}

/** Makes [target] from [source] without what is chosen; they are one file when the original is replaced. */
private class Cleaning(
    private val source: File,
    private val target: File,
    private val choice: CleanChoice,
    private val keepDate: Boolean,
) {
    private val before = FileState(source.length(), source.lastModified())

    fun run(cleaner: (PhotoBytes, CleanChoice) -> CleanResult): CleanedFile =
        PhotoFile(source).use { photo ->
            when (val result = cleaner(photo, choice)) {
                is CleanResult.Refused ->
                    CleanedFile.Failed(
                        when (result.reason) {
                            NotCleanable.NOT_SUPPORTED -> CleanFailure.NOT_SUPPORTED
                            NotCleanable.DAMAGED -> CleanFailure.DAMAGED
                        }
                    )
                is CleanResult.Cleaned ->
                    if (result.changes || source != target) {
                        write(photo, result)
                    } else {
                        CleanedFile.Done(target.path, now = null)
                    }
            }
        }

    private fun write(photo: PhotoFile, result: CleanResult.Cleaned): CleanedFile {
        // Hidden, so no gallery shows it half written; with a short name of its own, as the photo's can be too long.
        val partial = File.createTempFile(".cleaning", ".part", target.parentFile)
        try {
            FileOutputStream(partial).use { output ->
                val pieces = result.pieces.ifEmpty { listOf(Piece.Copy(Span(0, photo.size))) }
                pieces.forEach { output.write(it, photo) }
                output.fd.sync()
            }
            val failure =
                when {
                    !isClean(partial, photo.digest(result.picture)) || !looksTheSame(partial) ->
                        CleanFailure.NOT_VERIFIED
                    // Edited while this ran.
                    fileState(source.path) != before -> CleanFailure.CHANGED
                    source != target && target.exists() -> CleanFailure.NAME_TAKEN
                    !partial.renameTo(target) -> CleanFailure.NOT_ALLOWED
                    else -> null
                }
            if (failure != null) return CleanedFile.Failed(failure)
            if (keepDate) target.setLastModified(before.modifiedMillis)
            return CleanedFile.Done(target.path, FileState(target.length(), target.lastModified()))
        } finally {
            partial.delete() // renamed when all went well: then there is nothing to delete
        }
    }

    private fun FileOutputStream.write(piece: Piece, photo: PhotoFile) =
        when (piece) {
            is Piece.Bytes -> write(piece.bytes)
            is Piece.Copy -> photo.inParts(piece.span, ::write)
            is Piece.Zeros -> {
                val zeros = ByteArray(PART)
                for (at in 0 until piece.count step PART.toLong()) {
                    write(zeros, 0, minOf(PART.toLong(), piece.count - at).toInt())
                }
            }
        }

    /** Reads the cleaned file again: nothing is left to remove, and the compressed picture is the same. */
    private fun isClean(cleaned: File, picture: ByteArray): Boolean =
        PhotoFile(cleaned).use { photo ->
            val again = MetadataCleaner.clean(photo, choice)
            again is CleanResult.Cleaned &&
                !again.found.has(choice) &&
                photo.digest(again.picture).contentEquals(picture)
        }

    /** A second opinion, from Android's own readers: same size and rotation, and no place when that was to go. */
    private fun looksTheSame(cleaned: File): Boolean {
        val exif = exifOf(cleaned.path)
        val hasPlace = MetadataKind.LOCATION in choice.kinds && exif?.getLatLong(FloatArray(2)) == true
        return !hasPlace && pixels(source) == pixels(cleaned) && turned(exifOf(source.path)) == turned(exif)
    }

    private fun pixels(file: File): Pair<Int, Int> {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, options)
        return options.outWidth to options.outHeight
    }

    /** HEIC and AVIF are turned by the picture's own properties, which are never touched. */
    private fun turned(exif: ExifInterface?): Int {
        val isTurnedByExif = target.extension.lowercase() !in setOf("heic", "heif", "avif", "hif")
        val value = if (isTurnedByExif) exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, 0) else null
        return value.takeIf { it != 0 } ?: ExifInterface.ORIENTATION_NORMAL
    }

    private fun PhotoFile.digest(spans: List<Span>): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        spans.forEach { inParts(it, digest::update) }
        return digest.digest()
    }

    private fun PhotoFile.inParts(span: Span, use: (ByteArray) -> Unit) {
        for (at in span.from until span.to step PART.toLong()) use(read(at, minOf(PART.toLong(), span.to - at).toInt()))
    }

    private companion object {
        const val PART = 64 * 1024
    }
}

/** For tests: no media scanner, and any [cleaner]; the check of what it made is always the real one. */
fun testMetadataFiles(
    cleaner: (PhotoBytes, CleanChoice) -> CleanResult = MetadataCleaner::clean,
): MetadataFiles = AndroidMetadataFiles(null, {}, cleaner)
