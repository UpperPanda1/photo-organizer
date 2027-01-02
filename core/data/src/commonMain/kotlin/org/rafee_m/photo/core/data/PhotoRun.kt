package org.rafee_m.photo.core.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.dedup.FileState

/**
 * Rewrites many photos, one after the other and one run at a time. Each photo stands for itself: one that fails does
 * not hold up the others. A photo is finished or untouched, whenever a run ends.
 */
internal class PhotoRun(
    private val announce: (Collection<String>) -> Unit,
    private val replaced: ReplacedFiles,
    private val dispatcher: CoroutineDispatcher,
) {
    private val lock = Mutex()

    /**
     * Calls [work] for each of [jobs]; [original] is the photo a job replaces, null when it makes a copy.
     * [onProgress] is called on a background thread after each with how many were dealt with. Between two photos
     * [goOn] is asked: false ends the run, and what it did until then is returned.
     */
    suspend fun <J> forEach(
        jobs: List<J>,
        onProgress: (Int) -> Unit,
        goOn: () -> Boolean,
        original: (J) -> RenameFile?,
        work: (J) -> CleanedFile,
    ): RunResult<J> = lock.withLock {
        withContext(dispatcher) {
            val done = mutableListOf<Pair<J, CleanedFile.Done>>()
            val failed = mutableListOf<Pair<J, CleanFailure>>()
            val changed = mutableListOf<String>()
            try {
                for (job in jobs) {
                    if (!goOn() || !currentCoroutineContext().isActive) break
                    when (val result = work(job)) {
                        is CleanedFile.Failed -> failed += job to result.reason
                        is CleanedFile.Done -> {
                            done += job to result
                            val now = result.now
                            if (now != null) {
                                changed += result.path
                                original(job)?.let { withContext(NonCancellable) { tell(it, now) } }
                            }
                        }
                    }
                    onProgress(done.size + failed.size)
                }
            } finally {
                announce(changed)
            }
            RunResult(done, failed)
        }
    }

    /**
     * On a full phone the record stays behind: Swipe & Organize then refuses the photo as changed, which is safe; a
     * saved scan can take it for what it was (`handoff.md` §13).
     */
    private suspend fun tell(file: RenameFile, now: FileState) {
        written { replaced.replaced(file.path, FileState(file.sizeBytes, file.modifiedMillis), now) }
    }
}

internal data class RunResult<J>(val done: List<Pair<J, CleanedFile.Done>>, val failed: List<Pair<J, CleanFailure>>)
