package org.rafee_m.photo.feature.batch

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.batch.RenameBatch
import org.rafee_m.photo.core.batch.RenamePlan
import org.rafee_m.photo.core.data.BatchRenamer
import org.rafee_m.photo.core.data.RenameFailure
import org.rafee_m.photo.core.data.RenameOutcome
import org.rafee_m.photo.core.data.RenameRecord

/** A rename, or its undo, as a screen shows it. */
sealed interface RenameRun {
    data object Idle : RenameRun

    /** [fraction] of the work is done (0 to 1). */
    data class Running(val undoing: Boolean, val fraction: Float) : RenameRun

    data class Renamed(val files: Int) : RenameRun

    /** The first names are back, except for the files at [left]: they or their first names changed since. */
    data class Undone(val left: List<String>) : RenameRun

    /** An undo that could not start: the files keep their new names, and it can be tried again. */
    data class NotUndone(val cause: StopCause) : RenameRun

    /** Half done: it can be continued, or undone unless it already is an undo ([undoing]). */
    data class Stopped(val undoing: Boolean, val cause: StopCause) : RenameRun {
        /**
         * False when going on would stop at the same file again: it is gone, or another one now. An undo is worked out
         * anew from the storage each time, so it always gets past such a file.
         */
        val canContinue: Boolean
            get() = undoing || (cause as? StopCause.AtFile)?.reason !in NotAsPlanned
    }

    /** Files changed since the preview was made. Nothing was renamed. */
    data object Outdated : RenameRun

    /** Nothing was renamed: the first file was refused, or the rename could not be written down (full storage). */
    data class NotStarted(val cause: StopCause) : RenameRun
}

private val NotAsPlanned = setOf(RenameFailure.MISSING, RenameFailure.CHANGED)

sealed interface StopCause {
    data object User : StopCause

    data class AtFile(val path: String, val reason: RenameFailure) : StopCause

    /** The app's own records could not be written (full storage). */
    data object NotSaved : StopCause

    /** A rename from before is still half done. */
    data object Earlier : StopCause
}

/** Runs one rename, continuation or undo at a time in [scope] and says how it goes. Use from the main thread. */
class RenameRunner(private val renamer: BatchRenamer, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow<RenameRun>(RenameRun.Idle)
    val state: StateFlow<RenameRun> = mutableState.asStateFlow()
    private var job: Job? = null

    fun start(batch: RenameBatch, plan: RenamePlan) =
        launch(isNew = true, undoing = { false }) { renamer.start(batch, plan, it) }

    /** Goes on in the direction the batch had. */
    fun resume() = launch(isNew = false, undoing = { it?.undoing == true }) { renamer.resume(it) }

    fun undo() = launch(isNew = false, undoing = { true }) { renamer.undo(it) }

    /** Leaves a half-done batch as it is, for good. */
    fun forget() {
        if (state.value is RenameRun.Running) return
        scope.launch {
            try {
                withContext(NonCancellable) { renamer.forget() }
            } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
                mutableState.value =
                    RenameRun.Stopped(undoing = renamer.last.first()?.undoing == true, StopCause.NotSaved)
            }
        }
    }

    /** Stops after the file being renamed. */
    fun stop() {
        job?.cancel()
    }

    /** The result was read. */
    fun close() {
        if (state.value !is RenameRun.Running) mutableState.value = RenameRun.Idle
    }

    private fun launch(
        isNew: Boolean,
        undoing: (RenameRecord?) -> Boolean,
        work: suspend (onProgress: (Int, Int) -> Unit) -> RenameOutcome,
    ) {
        if (state.value is RenameRun.Running) return
        mutableState.value = RenameRun.Running(undoing(null), 0f)
        job = scope.launch {
            var before: RenameRecord? = null
            mutableState.value = try {
                before = renamer.last.first()
                val back = undoing(before)
                val outcome = work { done, total ->
                    mutableState.value = RenameRun.Running(back, if (total == 0) 1f else done.toFloat() / total)
                }
                when (outcome) {
                    is RenameOutcome.Finished if back -> RenameRun.Undone(outcome.left)
                    is RenameOutcome.Finished -> RenameRun.Renamed(renamer.last.first()?.photos ?: 0)
                    is RenameOutcome.Stopped ->
                        cutOff(before, isNew, back, StopCause.AtFile(outcome.path, outcome.reason))
                    is RenameOutcome.Outdated -> RenameRun.Outdated
                    RenameOutcome.Unfinished -> RenameRun.Stopped(before?.undoing == true, StopCause.Earlier)
                }
            } catch (_: CancellationException) {
                cutOff(before, isNew, undoing(before), StopCause.User)
            } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
                // The database: what was renamed is found out from the storage when the user goes on.
                cutOff(before, isNew, undoing(before), StopCause.NotSaved)
            }
        }
    }

    /** What is left to do, by the journal: the tap on Stop can also come before the first file or after the last. */
    private suspend fun cutOff(before: RenameRecord?, isNew: Boolean, back: Boolean, cause: StopCause): RenameRun =
        withContext(NonCancellable) {
            val now = renamer.last.first()
            when {
                isNew && now?.id == before?.id ->
                    if (cause == StopCause.User) RenameRun.Idle else RenameRun.NotStarted(cause)
                now == null -> RenameRun.Undone(emptyList())
                !now.isFinished -> RenameRun.Stopped(now.undoing, cause)
                back -> if (cause == StopCause.User) RenameRun.Idle else RenameRun.NotUndone(cause)
                else -> RenameRun.Renamed(now.photos)
            }
        }
}
