package org.rafee_m.photo.core.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.CleanChoice
import org.rafee_m.photo.core.batch.metadata.Look
import org.rafee_m.photo.core.dedup.FileState

/** One photo to clean. [copy]: the path of the cleaned copy, null: the photo itself is replaced. */
data class CleanJob(val file: RenameFile, val copy: String?)

/** Why a photo was not cleaned. It is as it was, and no copy was made. */
enum class CleanFailure {
    MISSING,

    /** It was edited or replaced since the list was made. */
    CHANGED,

    /** A file type whose metadata the app does not remove. */
    NOT_SUPPORTED,

    /** Damaged, or built in a way the app does not know. */
    DAMAGED,

    /** The cleaned file did not pass the check, so it was thrown away. */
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
    /** The file at [path] holds nothing of what was to go. [now]: its size and date; null: it was never touched. */
    data class Done(val path: String, val now: FileState?) : CleanedFile

    data class Failed(val reason: CleanFailure) : CleanedFile
}

/** What came of a run: [done] photos in order, and those that failed. The rest was not reached (stopped). */
data class CleanOutcome(val done: List<CleanJob>, val failed: List<Pair<CleanJob, CleanFailure>>)

/** Reading and writing photos to remove their metadata. */
interface MetadataFiles {
    /** What each of [files] holds, in the same order; a file that cannot be read has a problem. Reads heads only. */
    suspend fun look(files: List<RenameFile>): List<Look>

    /**
     * Makes the cleaned file under a temporary name, checks it, and only then gives it its name. Whatever goes wrong,
     * the original is whole and nothing is left behind. [keepDate]: with the original's date changed. Blocks.
     */
    fun clean(job: CleanJob, choice: CleanChoice, keepDate: Boolean): CleanedFile

    /** See [FileOperations.announce]. */
    fun announce(paths: Collection<String>)
}

/** Whoever has to know that a file was replaced by a cleaned one. */
fun interface ReplacedFiles {
    /** The file at [path] was [before] and is [now]; it still shows the same picture. */
    suspend fun replaced(path: String, before: FileState, now: FileState)
}

/**
 * Cleans many photos, one after the other and one run at a time. Each photo stands for itself: one that fails does not
 * hold up the others. A photo is finished or untouched, whenever a run ends.
 */
class BatchCleaner(
    private val files: MetadataFiles,
    private val replaced: ReplacedFiles,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val lock = Mutex()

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
    ): CleanOutcome = lock.withLock {
        withContext(dispatcher) {
            val done = mutableListOf<CleanJob>()
            val failed = mutableListOf<Pair<CleanJob, CleanFailure>>()
            val changed = mutableListOf<String>()
            try {
                for (job in jobs) {
                    if (!goOn() || !currentCoroutineContext().isActive) break
                    when (val result = files.clean(job, choice, keepDate)) {
                        is CleanedFile.Failed -> failed += job to result.reason
                        is CleanedFile.Done -> {
                            done += job
                            val now = result.now
                            if (now != null) {
                                changed += result.path
                                if (job.copy == null) withContext(NonCancellable) { tell(job.file, now) }
                            }
                        }
                    }
                    onProgress(done.size + failed.size)
                }
            } finally {
                files.announce(changed)
            }
            CleanOutcome(done, failed)
        }
    }

    /** On a full phone the record stays behind: Swipe & Organize then refuses the photo as changed, which is safe. */
    private suspend fun tell(file: RenameFile, now: FileState) {
        written { replaced.replaced(file.path, FileState(file.sizeBytes, file.modifiedMillis), now) }
    }
}
