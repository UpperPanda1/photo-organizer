package org.rafee_m.photo.core.data

import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.rafee_m.photo.core.batch.RenameStep
import org.rafee_m.photo.core.batch.whereFilesAre
import org.rafee_m.photo.core.dedup.FileState

/**
 * The last batch rename: what a screen offers to undo, or, when the app was cut off, to finish. [photos] got another
 * name; [done] of [total] steps are known to be carried out.
 */
data class RenameRecord(
    val id: Long,
    val tag: String,
    val startedAt: Long,
    val photos: Int,
    val done: Int,
    val total: Int,
    val undoing: Boolean,
) {
    /** Nothing left to do, so another batch may start. An undo ends with the record gone. */
    val isFinished: Boolean get() = !undoing && done == total
}

/** A step and the file it renames, as it was when the batch was planned. */
internal data class JournalStep(val step: RenameStep, val file: FileState)

/**
 * Remembers the last batch rename, and moves everything the app saved about a file to its new path in the same
 * transaction that counts the rename as done. So the database always agrees with itself, and at most the renames since
 * the last [advance] are missing in it (see `stepsDone`).
 */
@Suppress("TooManyFunctions") // One per thing that can happen to a batch.
class RenameJournal internal constructor(private val db: PhotoDatabase, private val now: () -> Long) : ReplacedFiles {
    private val dao = db.renameDao()

    val last: Flow<RenameRecord?> = dao.observeLast().map { it?.toRecord() }

    internal suspend fun current(): RenameRecord? = dao.last()?.toRecord()

    internal suspend fun steps(id: Long): List<JournalStep> = dao.steps(id).map {
        JournalStep(RenameStep(it.fromPath, it.toPath), FileState(it.sizeBytes, it.modifiedMillis))
    }

    /** Unique to a batch, short, and safe in a file name. */
    internal fun newTag(): String = now().toString(TAG_RADIX)

    /** The batch before stays until a file of this one is renamed ([advance]): if none can be, it is still the last. */
    internal suspend fun begin(tag: String, photos: Int, steps: List<JournalStep>): Long = write {
        val batch = RenameBatchEntity(
            tag = tag,
            startedAt = now(),
            photos = photos,
            done = 0,
            total = steps.size,
            undoing = false,
        )
        dao.insertBatch(batch).also { id -> dao.insertSteps(steps.rows(id, 0)) }
    }

    /**
     * The batch [id] got to [done]; [carriedOut] are the steps since the last call. Only the last batch can be undone,
     * so the one before goes now.
     */
    internal suspend fun advance(id: Long, done: Int, carriedOut: List<RenameStep>) = write {
        dao.deleteBatchesBefore(id)
        dao.followRenames(db.dedupDao(), whereFilesAre(carriedOut).filter { it.from != it.to })
        dao.setDone(id, done)
    }

    /** From here on the batch [id] goes back: [steps] replace those after the first [done]. */
    internal suspend fun turnBack(id: Long, done: Int, steps: List<JournalStep>) = write {
        dao.deleteStepsFrom(id, done)
        dao.insertSteps(steps.rows(id, done))
        dao.setUndoing(id, done + steps.size)
    }

    /** Every file of the batch [id] has the name it had before it. */
    internal suspend fun drop(id: Long) = dao.deleteBatch(id)

    internal suspend fun forget() = dao.clear()

    /**
     * Whatever knew the file as it was knows it as it is: decisions, or Apply would take it for another photo, and the
     * last rename, or it could not be undone for this one. What a scan for duplicates read from it is forgotten: the
     * new file can have the old size and date, and would still count as the same bytes as a copy made before.
     */
    override suspend fun replaced(path: String, before: FileState, now: FileState) = write {
        dao.updateItemFile(path, before.sizeBytes, before.modifiedMillis, now.sizeBytes, now.modifiedMillis)
        dao.updateStepFile(path, before.sizeBytes, before.modifiedMillis, now.sizeBytes, now.modifiedMillis)
        db.dedupDao().deleteHashes(listOf(path))
    }

    private fun List<JournalStep>.rows(id: Long, start: Int) = mapIndexed { i, (step, file) ->
        RenameStepEntity(id, start + i, step.from, step.to, file.sizeBytes, file.modifiedMillis)
    }

    private fun RenameBatchEntity.toRecord() = RenameRecord(id, tag, startedAt, photos, done, total, undoing)

    private suspend fun <T> write(block: suspend () -> T): T =
        db.useWriterConnection { connection -> connection.immediateTransaction { block() } }

    private companion object {
        const val TAG_RADIX = 36
    }
}
