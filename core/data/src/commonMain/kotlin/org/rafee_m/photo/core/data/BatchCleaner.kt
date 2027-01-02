package org.rafee_m.photo.core.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.CleanChoice
import org.rafee_m.photo.core.batch.metadata.Look
import org.rafee_m.photo.core.batch.metadata.TagEdit
import org.rafee_m.photo.core.batch.metadata.TagLook
import org.rafee_m.photo.core.dedup.FileState

/** One photo to clean. [copy]: the path of the cleaned copy, null: the photo itself is replaced. */
data class CleanJob(val file: RenameFile, val copy: String?)

/** Why a photo was not cleaned or tagged. It is as it was, and no copy was made. */
enum class CleanFailure {
    MISSING,

    /** It was edited or replaced since the list was made. */
    CHANGED,

    /** A file type whose metadata the app does not remove. */
    NOT_SUPPORTED,

    /** Damaged, or built in a way the app does not know. */
    DAMAGED,

    /** More tags than a JPEG can hold. */
    NO_ROOM,

    /** The new file did not pass the check, so it was thrown away. */
    NOT_VERIFIED,

    /** Something has the copy's name by now. */
    NAME_TAKEN,

    /** The system refused (no access, read-only storage). */
    NOT_ALLOWED,
    NO_SPACE,

    /** Its storage, or that of the copy, is not connected. */
    NO_STORAGE,
}

sealed interface CleanedFile {
    /**
     * The file at [path] is as it was to be. [now]: its size and date; null: it was so before and never touched.
     * [undo]: the way back, only for tags.
     */
    data class Done(val path: String, val now: FileState?, val undo: TagUndo? = null) : CleanedFile

    data class Failed(val reason: CleanFailure) : CleanedFile
}

/** What came of a run: [done] photos in order, and those that failed. The rest was not reached (stopped). */
data class CleanOutcome(val done: List<CleanJob>, val failed: List<Pair<CleanJob, CleanFailure>>)

/** Reading and writing photos to remove their metadata, or to change their tags. */
interface MetadataFiles {
    /** What each of [files] holds, in the same order; a file that cannot be read has a problem. Reads heads only. */
    suspend fun look(files: List<RenameFile>): List<Look>

    /**
     * Makes the cleaned file under a temporary name, checks it, and only then gives it its name. Whatever goes wrong,
     * the original is whole and nothing is left behind. [keepDate]: with the original's date changed. Blocks.
     */
    fun clean(job: CleanJob, choice: CleanChoice, keepDate: Boolean): CleanedFile

    /** The tags of each of [files], in the same order. Reads heads only. */
    suspend fun tags(files: List<RenameFile>): List<TagLook>

    /** Changes the tags in the photo itself, as safely as [clean]. Blocks. */
    fun tag(file: RenameFile, edit: TagEdit, keepDate: Boolean): CleanedFile

    /** Makes the photo byte for byte what it was before its tags were changed, its date included. Blocks. */
    fun takeBack(undo: TagUndo): CleanedFile

    /** See [FileOperations.announce]. */
    fun announce(paths: Collection<String>)
}

/** Whoever has to know that a file was replaced by a cleaned or tagged one. */
fun interface ReplacedFiles {
    /** The file at [path] was [before] and is [now]; it still shows the same picture. */
    suspend fun replaced(path: String, before: FileState, now: FileState)
}

/** Removes metadata from many photos; see [PhotoRun] for what holds for a run. */
class BatchCleaner(
    private val files: MetadataFiles,
    replaced: ReplacedFiles,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val run = PhotoRun(files::announce, replaced, dispatcher)

    /**
     * [onProgress] is called on a background thread after each photo with how many were dealt with. Between two photos
     * [goOn] is asked: false ends the run, and what it did until then is returned.
     */
    suspend fun clean(
        jobs: List<CleanJob>,
        choice: CleanChoice,
        keepDate: Boolean,
        onProgress: (Int) -> Unit = {},
        goOn: () -> Boolean = { true },
    ): CleanOutcome {
        val (done, failed) = run.forEach(jobs, onProgress, goOn, { job -> job.file.takeIf { job.copy == null } }) {
            files.clean(it, choice, keepDate)
        }
        return CleanOutcome(done.map { it.first }, failed)
    }
}
