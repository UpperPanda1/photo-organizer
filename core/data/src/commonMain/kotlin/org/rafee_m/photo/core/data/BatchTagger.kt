package org.rafee_m.photo.core.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.Piece
import org.rafee_m.photo.core.batch.metadata.TagEdit
import org.rafee_m.photo.core.dedup.FileState

/**
 * The way back for one photo whose tags were changed: [pieces] of the [written] file, which is as it is [now], with
 * what that left out, make the [original] again, last changed at [modifiedMillis]. Both files by their SHA-256. Small:
 * no part of the picture is in it.
 */
class TagUndo internal constructor(
    val path: String,
    internal val now: FileState,
    internal val pieces: List<Piece>,
    internal val written: ByteArray,
    internal val original: ByteArray,
    internal val modifiedMillis: Long,
) {
    /** The photo as its tags were changed. */
    internal val tagged: RenameFile get() = RenameFile(path, now.sizeBytes, now.modifiedMillis)
}

/**
 * What came of a run: [done] photos in order (those that had the tags already too), the way back for those that were
 * changed, and those that failed. The rest was not reached (stopped).
 */
class TagOutcome(
    val done: List<RenameFile>,
    val undo: List<TagUndo>,
    val failed: List<Pair<RenameFile, CleanFailure>>,
)

/** What came of an undo: photos that are as they were, and those that failed. The rest was not reached (stopped). */
class TagUndoOutcome(val done: List<TagUndo>, val failed: List<Pair<TagUndo, CleanFailure>>)

/** Changes the tags of many photos; see [PhotoRun] for what holds for a run. */
class BatchTagger(
    private val files: MetadataFiles,
    replaced: ReplacedFiles,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val run = PhotoRun(files::announce, replaced, dispatcher)

    /** [keepDate]: the photos keep the date they were last changed. [onProgress] and [goOn]: as in [BatchCleaner]. */
    suspend fun tag(
        photos: List<RenameFile>,
        edit: TagEdit,
        keepDate: Boolean,
        onProgress: (Int) -> Unit = {},
        goOn: () -> Boolean = { true },
    ): TagOutcome {
        val (done, failed) = run.forEach(photos, onProgress, goOn, { it }) { files.tag(it, edit, keepDate) }
        return TagOutcome(done.map { it.first }, done.mapNotNull { it.second.undo }, failed)
    }

    /** Makes each photo what it was; one that was changed since is left alone. */
    suspend fun undo(
        photos: List<TagUndo>,
        onProgress: (Int) -> Unit = {},
        goOn: () -> Boolean = { true },
    ): TagUndoOutcome {
        val (done, failed) = run.forEach(photos, onProgress, goOn, { it.tagged }, files::takeBack)
        return TagUndoOutcome(done.map { it.first }, failed)
    }
}
