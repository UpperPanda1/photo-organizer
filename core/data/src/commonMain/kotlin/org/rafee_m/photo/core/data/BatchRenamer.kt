package org.rafee_m.photo.core.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.batch.RenameBatch
import org.rafee_m.photo.core.batch.RenamePlan
import org.rafee_m.photo.core.batch.RenameStep
import org.rafee_m.photo.core.batch.nameKey
import org.rafee_m.photo.core.batch.stepsDone
import org.rafee_m.photo.core.batch.wayBack
import org.rafee_m.photo.core.batch.whereFilesAre
import org.rafee_m.photo.core.dedup.FileState

/** Why a batch stopped at a file. */
enum class RenameFailure {
    /** The file is gone. */
    MISSING,

    /** It was edited or replaced since the batch was planned. */
    CHANGED,

    /** Another file has the new name by now. */
    NAME_TAKEN,

    /** The system refused (no access, read-only storage). */
    NOT_ALLOWED,

    /** Its storage is not connected (an SD card taken out). */
    NO_STORAGE,
}

sealed interface RenameOutcome {
    /** All done. [left], after an undo: files that keep their new name, as they or their first name changed since. */
    data class Finished(val left: List<String>) : RenameOutcome

    /**
     * Stopped at the file at [path]. The batch can be continued ([BatchRenamer.resume]) or undone, unless that was
     * the first file of a new one: then nothing was renamed, and [BatchRenamer.last] is the batch before.
     */
    data class Stopped(val path: String, val reason: RenameFailure) : RenameOutcome

    /** Nothing was renamed: these files changed, went or came since the plan was made. Read them again. */
    data class Outdated(val paths: List<String>) : RenameOutcome

    /** Nothing was renamed: the batch before is half done and has to be continued or undone first. */
    data object Unfinished : RenameOutcome
}

/**
 * Carries out batch renames, one at a time, so that no file is ever replaced and every batch can be finished or undone
 * later, also after the app was killed at any point. It stops at the first file that cannot be renamed: the plan holds
 * only as a whole, and a card taken out would fail every file after it.
 *
 * Cancelling the caller's coroutine stops after the file being renamed; [last] then offers to go on. Progress is
 * reported on a background thread, in steps. A failing database write is thrown; the next [resume] or [undo] finds out
 * from the storage what was done. Do not run it while a session's screen is open: its items keep the old paths.
 */
class BatchRenamer(
    private val journal: RenameJournal,
    private val files: RenameFiles,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val lock = Mutex()

    /** The last batch, null when there is none to undo. */
    val last: Flow<RenameRecord?> = journal.last

    /** Renames as [plan], made by [batch], says. */
    suspend fun start(
        batch: RenameBatch,
        plan: RenamePlan,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
    ): RenameOutcome = alone {
        val tag = journal.newTag()
        val steps = batch.steps(plan, tag)
        val outdated = files.outdated(plan, steps)
        when {
            steps.isEmpty() -> RenameOutcome.Finished(emptyList())
            journal.current()?.isFinished == false -> RenameOutcome.Unfinished
            outdated.isNotEmpty() -> RenameOutcome.Outdated(outdated)
            else -> {
                val known = files.recognised(steps)
                val id = journal.begin(tag, plan.renamed, known)
                runNew(id, known, onProgress) ?: RenameOutcome.Finished(emptyList())
            }
        }
    }

    /**
     * Carries out a batch from its first step. One that renames nothing (a read-only card, Stop at once) leaves no
     * record: there is nothing to go on with. Only here is that certain: later, renames can be missing in the journal.
     */
    private suspend fun runNew(id: Long, steps: List<JournalStep>, onProgress: (Int, Int) -> Unit): RenameOutcome? {
        var any = false
        try {
            return run(id, steps, from = 0) { done, total ->
                any = true
                onProgress(done, total)
            }
        } finally {
            if (!any) withContext(NonCancellable) { journal.drop(id) }
        }
    }

    /** Goes on with a batch that was stopped or cut off, in the direction it had. */
    suspend fun resume(onProgress: (Int, Int) -> Unit = { _, _ -> }): RenameOutcome = alone {
        val record = journal.current()
        when {
            record == null || record.isFinished -> RenameOutcome.Finished(emptyList())
            record.undoing -> goBack(record, onProgress)
            else -> {
                val steps = journal.steps(record.id)
                run(record.id, steps, catchUp(record, steps), onProgress) ?: RenameOutcome.Finished(emptyList())
            }
        }
    }

    /** Gives the files of the last batch their first names back, wherever it got to. */
    suspend fun undo(onProgress: (Int, Int) -> Unit = { _, _ -> }): RenameOutcome = alone {
        journal.current()?.let { goBack(it, onProgress) } ?: RenameOutcome.Finished(emptyList())
    }

    /**
     * Leaves the last batch as it is: its files keep the names they have now, and another batch may start. The way out
     * when it can be neither continued nor undone, such as when its card is lost.
     */
    suspend fun forget(): Unit = alone {
        // What was renamed takes along what the app saved about it.
        journal.current()?.let { catchUp(it, journal.steps(it.id)) }
        journal.forget()
    }

    private suspend fun goBack(record: RenameRecord, onProgress: (Int, Int) -> Unit): RenameOutcome {
        val steps = journal.steps(record.id)
        val done = steps.take(catchUp(record, steps))
        val now = HashMap<String, FileState>()
        for ((step, file) in done) {
            now -= step.from
            now[step.to] = file
        }
        // Without the card every file would look deleted, and the way back be forgotten.
        val unreachable = now.keys.find { !files.isConnected(it) }
        if (unreachable != null) return RenameOutcome.Stopped(unreachable, RenameFailure.NO_STORAGE)
        val back = wayBack(
            done.map { it.step },
            record.tag,
            canMove = { path -> now[path]?.let { files.state(path)?.isStill(it) } == true },
            isTaken = files::isTaken,
        )
        val backSteps = files.recognised(back.steps)
        journal.turnBack(record.id, done.size, backSteps)
        return run(record.id, done + backSteps, from = done.size, onProgress)
            ?: RenameOutcome.Finished(back.left.map { it.from }).also { journal.drop(record.id) }
    }

    /** Brings the journal up to what is on the storage, after the app was cut off, and returns how far that is. */
    private suspend fun catchUp(record: RenameRecord, steps: List<JournalStep>): Int {
        val done = stepsDone(steps.map { it.step }, record.done) { path, index ->
            files.state(path)?.isStill(steps[index].file) == true
        }
        if (done > record.done) journal.advance(record.id, done, steps.subList(record.done, done).map { it.step })
        return done
    }

    /** Carries out [steps] from number [from] on; null when all are done. */
    private suspend fun run(
        id: Long,
        steps: List<JournalStep>,
        from: Int,
        onProgress: (Int, Int) -> Unit,
    ): RenameOutcome.Stopped? {
        var at = from
        var saved = from
        suspend fun save() {
            if (at > saved) journal.advance(id, at, steps.subList(saved, at).map { it.step })
            saved = at
        }
        try {
            while (at < steps.size) {
                currentCoroutineContext().ensureActive()
                files.carryOut(steps[at])?.let { return RenameOutcome.Stopped(steps[at].step.from, it) }
                at++
                if (at - saved == SAVE_EVERY) save()
                onProgress(at - from, steps.size - from)
            }
            return null
        } finally {
            withContext(NonCancellable) {
                // From the first step on: an app that was killed told nobody. Before the write: that can fail (a full
                // phone), and screens that read the new names from it must not show pictures remembered by them.
                files.announce(steps.subList(0, at).flatMapTo(LinkedHashSet()) { listOf(it.step.from, it.step.to) })
                save()
            }
        }
    }

    /** One batch at a time (a second tap waits), off the main thread. */
    private suspend fun <T> alone(block: suspend () -> T): T = lock.withLock { withContext(dispatcher) { block() } }

    private companion object {
        /** Renames per database write: a write each would cost as much as the renames. */
        const val SAVE_EVERY = 200
    }
}

private fun RenameFiles.carryOut(next: JournalStep): RenameFailure? {
    val (from, to) = next.step
    val state = state(from)
    return when {
        state == null -> if (isConnected(from)) RenameFailure.MISSING else RenameFailure.NO_STORAGE
        !state.isStill(next.file) -> RenameFailure.CHANGED
        isTaken(to) -> RenameFailure.NAME_TAKEN
        rename(from, to) -> null
        else -> RenameFailure.NOT_ALLOWED
    }
}

/** Files of [plan] that are not as listed, and new names that something outside the batch has by now. */
private fun RenameFiles.outdated(plan: RenamePlan, steps: List<RenameStep>): List<String> {
    val listed = plan.items.associate { it.file.path to it.file }
    val changed = whereFilesAre(steps).map { it.from }.filterNot { path ->
        val state = state(path)
        state != null && listed[path]?.let { state.matches(it.sizeBytes, it.modifiedMillis) } != false
    }
    val leaving = steps.mapTo(HashSet()) { nameKey(it.from) }
    return changed + steps.map { it.to }.filter { nameKey(it) !in leaving && isTaken(it) }
}

/** [steps] with the file each one renames, followed from step to step, as it is now. */
private fun RenameFiles.recognised(steps: List<RenameStep>): List<JournalStep> {
    val states = HashMap<String, FileState>()
    return steps.map { step ->
        // One gone within the last moment: a state no file has, so its step will stop there.
        val file = states.remove(step.from) ?: state(step.from) ?: FileState(-1, -1)
        states[step.to] = file
        JournalStep(step, file)
    }
}

private fun FileState.isStill(file: FileState) = matches(file.sizeBytes, file.modifiedMillis)
