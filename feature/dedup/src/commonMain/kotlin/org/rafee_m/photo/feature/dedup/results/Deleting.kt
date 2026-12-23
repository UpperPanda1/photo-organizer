package org.rafee_m.photo.feature.dedup.results

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.data.FileResult
import org.rafee_m.photo.core.dedup.ApplyCheck
import org.rafee_m.photo.core.dedup.DeleteCheck
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.feature.dedup.DedupDependencies

/** What Delete would remove now: the marked photos of every set, counted per kind, and the space they free. */
data class DeletePlan(val paths: Set<String>, val perKind: Map<SetKind, Int>, val bytes: Long) {
    val count: Int get() = paths.size
}

/** A photo that stayed, and why. */
data class NotDeleted(val path: String, val reason: NotDeletedReason)

enum class NotDeletedReason {
    /** The photo changed since the scan: its set may no longer be true. Scan again. */
    CHANGED,

    /** No photo kept in its set is still there unchanged: deleting could lose the picture. Scan again. */
    KEEPER_CHANGED,

    /** The system refused (no access, read-only storage): Retry may work. */
    REFUSED,
}

/** Deleting from the results, from the question to the outcome. */
sealed interface DeleteState {
    data object Idle : DeleteState

    /** Asking: deletion is permanent. */
    data class Confirm(val plan: DeletePlan) : DeleteState

    /** Confirmed; nothing is touched until [secondsLeft] runs out, and Undo cancels. */
    data class Waiting(val count: Int, val secondsLeft: Int) : DeleteState

    data class Running(val done: Int, val total: Int) : DeleteState

    /** [stopped]: Stop was tapped; what was not reached is unchanged. */
    data class Finished(
        val deleted: Int,
        val freedBytes: Long,
        val notDeleted: List<NotDeleted>,
        val stopped: Boolean,
    ) : DeleteState {
        val canRetry: Boolean get() = notDeleted.any { it.reason == NotDeletedReason.REFUSED }
    }
}

/** One photo to delete and the photos kept in its set, as the scan saw them. */
internal class Victim(val file: MediaFile, val kept: List<MediaFile>)

/**
 * Deletes one photo after the last check (`ApplyCheck`): itself unchanged since the scan, and a kept photo of its set
 * still there, unchanged and a different file. Returns null when it was deleted or was already gone.
 */
internal suspend fun DedupDependencies.deleteChecked(victim: Victim): NotDeletedReason? = withContext(Dispatchers.IO) {
    val check = ApplyCheck.check(
        victim = victim.file,
        now = files.state(victim.file.path),
        kept = victim.kept.map { it to files.state(it.path) },
        sameFile = files::sameFile,
    )
    when (check) {
        DeleteCheck.CHANGED -> NotDeletedReason.CHANGED
        DeleteCheck.NO_KEEPER -> NotDeletedReason.KEEPER_CHANGED
        // Gone: the file operations still tell a deleted file (done) from one whose storage is not connected.
        DeleteCheck.OK, DeleteCheck.GONE -> when (fileOperations.delete(victim.file.path)) {
            is FileResult.Done -> null
            is FileResult.Failed -> NotDeletedReason.REFUSED
        }
    }
}
