package org.rafee_m.photo.core.data

import android.content.Context
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.CleanChoice
import org.rafee_m.photo.core.batch.metadata.CleanResult
import org.rafee_m.photo.core.batch.metadata.Findings
import org.rafee_m.photo.core.batch.metadata.Look
import org.rafee_m.photo.core.batch.metadata.MetadataCleaner
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.core.batch.metadata.NotCleanable
import org.rafee_m.photo.core.batch.metadata.NotTaggable
import org.rafee_m.photo.core.batch.metadata.PhotoBytes
import org.rafee_m.photo.core.batch.metadata.Piece
import org.rafee_m.photo.core.batch.metadata.Span
import org.rafee_m.photo.core.batch.metadata.TagEdit
import org.rafee_m.photo.core.batch.metadata.TagEditor
import org.rafee_m.photo.core.batch.metadata.TagLook
import org.rafee_m.photo.core.batch.metadata.TagResult
import org.rafee_m.photo.core.batch.metadata.undoing
import org.rafee_m.photo.core.dedup.FileState
import java.io.File
import java.io.IOException

/**
 * Photos on shared storage, with plain file access (needs all-files access). [forgetPictures] empties the app's picture
 * cache, which knows pictures by path. Another [cleaner] or [tagger], or no [context] (no scanner), exist for tests
 * only.
 */
class AndroidMetadataFiles internal constructor(
    context: Context?,
    private val forgetPictures: () -> Unit,
    private val cleaner: (PhotoBytes, CleanChoice) -> CleanResult,
    private val tagger: (PhotoBytes, TagEdit) -> TagResult,
) : MetadataFiles {
    constructor(context: Context, forgetPictures: () -> Unit) :
        this(context, forgetPictures, MetadataCleaner::clean, TagEditor::edit)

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

    override fun clean(job: CleanJob, choice: CleanChoice, keepDate: Boolean): CleanedFile =
        safely(job) { source, target -> Cleaning(source, target, choice, keepDate).run(cleaner) }

    override suspend fun tags(files: List<RenameFile>): List<TagLook> = files.mapReadingFiles { file ->
        try {
            PhotoFile(File(file.path)).use(TagEditor::look)
        } catch (_: IOException) {
            TagLook(emptyList(), NotTaggable.DAMAGED)
        } catch (@Suppress("TooGenericExceptionCaught") _: RuntimeException) {
            TagLook(emptyList(), NotTaggable.DAMAGED)
        }
    }

    override fun tag(file: RenameFile, edit: TagEdit, keepDate: Boolean): CleanedFile =
        safely(CleanJob(file, copy = null)) { source, _ -> Tagging(source, keepDate).run(edit, tagger) }

    override fun takeBack(undo: TagUndo): CleanedFile =
        safely(CleanJob(undo.tagged, copy = null)) { source, _ -> Tagging(source, keepDate = false).takeBack(undo) }

    /** Does [work] on the file and its copy, the same file when there is none, if nothing speaks against it. */
    private fun safely(job: CleanJob, work: (File, File) -> CleanedFile): CleanedFile {
        val source = File(job.file.path)
        val target = job.copy?.let(::File) ?: source
        val problem = problemWith(source, job.file) ?: problemWith(target, job)
        if (problem != null) return CleanedFile.Failed(problem)
        return try {
            work(source, target)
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
    keepDate: Boolean,
) {
    private val rewrite = PhotoRewrite(source, target, keepDate)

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
                        val pieces = result.pieces.ifEmpty { listOf(Piece.Copy(Span(0, photo.size))) }
                        rewrite.write(photo, pieces) { written ->
                            isClean(written, photo.digest(result.picture)) &&
                                !hasPlace(written) &&
                                rewrite.looksTheSame(written)
                        }
                    } else {
                        CleanedFile.Done(target.path, now = null)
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

    /** Whether Android still finds a place that was to go. */
    private fun hasPlace(cleaned: File): Boolean =
        MetadataKind.LOCATION in choice.kinds && exifOf(cleaned.path)?.getLatLong(FloatArray(2)) == true
}

/** Gives [source] the tags it is to have, or takes them back. */
private class Tagging(private val source: File, keepDate: Boolean) {
    private val rewrite = PhotoRewrite(source, source, keepDate)

    fun run(edit: TagEdit, editor: (PhotoBytes, TagEdit) -> TagResult): CleanedFile =
        PhotoFile(source).use { photo ->
            when (val result = editor(photo, edit)) {
                is TagResult.Refused ->
                    CleanedFile.Failed(
                        when (result.reason) {
                            NotTaggable.NOT_SUPPORTED -> CleanFailure.NOT_SUPPORTED
                            NotTaggable.DAMAGED -> CleanFailure.DAMAGED
                            NotTaggable.NO_ROOM -> CleanFailure.NO_ROOM
                        }
                    )
                is TagResult.Edited -> if (result.changes) write(photo, result) else CleanedFile.Done(source.path, null)
            }
        }

    private fun write(photo: PhotoFile, result: TagResult.Edited): CleanedFile {
        val modified = source.lastModified()
        // Worked out while the original is there.
        val back = result.pieces.undoing(photo)
        val original = photo.digest()
        var digest = ByteArray(0)
        val written = rewrite.write(photo, result.pieces) { file ->
            digest = PhotoFile(file).use { it.digest() }
            isTagged(file, result.tags, photo.digest(result.untouched)) && rewrite.looksTheSame(file)
        }
        return if (written is CleanedFile.Done && written.now != null) {
            written.copy(undo = TagUndo(written.path, written.now, back, digest, original, modified))
        } else {
            written
        }
    }

    /** Reads the written file again: it has the tags, and all that says nothing of tags is the same. */
    private fun isTagged(written: File, tags: List<String>, untouched: ByteArray): Boolean =
        PhotoFile(written).use { photo ->
            val again = TagEditor.edit(photo, TagEdit())
            again is TagResult.Edited &&
                again.tags.toSet() == tags.toSet() &&
                photo.digest(again.untouched).contentEquals(untouched)
        }

    fun takeBack(undo: TagUndo): CleanedFile =
        PhotoFile(source).use { photo ->
            // Another program's change can keep size and date: it must not be undone with ours.
            if (!photo.digest().contentEquals(undo.written)) return CleanedFile.Failed(CleanFailure.CHANGED)
            val original = { written: File -> PhotoFile(written).use { it.digest() }.contentEquals(undo.original) }
            val written = rewrite.write(photo, undo.pieces, original)
            if (written is CleanedFile.Done) {
                source.setLastModified(undo.modifiedMillis)
                written.copy(now = FileState(source.length(), source.lastModified()))
            } else {
                written
            }
        }
}

/** For tests: no media scanner, and any [cleaner] and [tagger]; the check of what they made is always the real one. */
fun testMetadataFiles(
    tagger: (PhotoBytes, TagEdit) -> TagResult = TagEditor::edit,
    cleaner: (PhotoBytes, CleanChoice) -> CleanResult = MetadataCleaner::clean,
): MetadataFiles = AndroidMetadataFiles(null, {}, cleaner, tagger)
