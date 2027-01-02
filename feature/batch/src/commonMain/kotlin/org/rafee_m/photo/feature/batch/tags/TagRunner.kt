package org.rafee_m.photo.feature.batch.tags

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.TagEdit
import org.rafee_m.photo.core.data.BatchTagger
import org.rafee_m.photo.core.data.CleanFailure
import org.rafee_m.photo.core.data.TagUndo
import kotlin.concurrent.Volatile

/** A change of tags as the screen shows it. */
sealed interface TagRun {
    /** Nothing runs. [open]: photos changed so far by a job that is gone on with; they can still be undone. */
    data class Idle(val open: Int = 0) : TagRun

    data class Running(val done: Int, val total: Int, val undoing: Boolean) : TagRun

    /** A run that ended. [failed]: name and reason. [touched]: paths of the photos it wrote to. */
    sealed interface Ended : TagRun {
        val failed: List<Pair<String, CleanFailure>>
        val touched: Set<String>
    }

    /** [done] photos have their new tags. [rest]: paths of those not done, failed or not reached. */
    data class Finished(
        val done: Int,
        override val failed: List<Pair<String, CleanFailure>>,
        val rest: Set<String>,
        val canUndo: Boolean,
        override val touched: Set<String>,
    ) : Ended {
        val wasStopped: Boolean get() = rest.size > failed.size
    }

    /** [done] photos are as they were; [rest] others keep their new tags, failed or not reached. */
    data class Undone(
        val done: Int,
        override val failed: List<Pair<String, CleanFailure>>,
        val rest: Int,
        override val touched: Set<String>,
    ) : Ended {
        val wasStopped: Boolean get() = rest > failed.size
    }
}

/**
 * Changes tags in one run at a time in [scope] and says how it goes. What is gone on with after a stop or a failure
 * belongs to the run before: the count and the undo are for all of it, until the result is closed. Use from the main
 * thread.
 */
class TagRunner(private val tagger: BatchTagger, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow<TagRun>(TagRun.Idle())
    val state: StateFlow<TagRun> = mutableState.asStateFlow()

    private val done = HashSet<String>()

    /** In the order they were made; a photo that was changed twice is in it twice. */
    private var wayBack = emptyList<TagUndo>()

    @Volatile
    private var stopped = false

    fun start(photos: List<RenameFile>, edit: TagEdit, keepDate: Boolean) {
        if (photos.isEmpty()) return
        run(photos.size, undoing = false) { onProgress ->
            val outcome = tagger.tag(photos, edit, keepDate, onProgress) { !stopped }
            val now = outcome.done.mapTo(HashSet()) { it.path }
            done += now
            wayBack = wayBack + outcome.undo
            TagRun.Finished(
                done = done.size,
                failed = outcome.failed.map { (photo, reason) -> photo.name to reason },
                rest = photos.map { it.path }.filterTo(LinkedHashSet()) { it !in now },
                canUndo = wayBack.isNotEmpty(),
                touched = now,
            )
        }
    }

    /** Takes back everything since the result before was closed, the newest change first. */
    fun undo() {
        val all = wayBack
        if (all.isEmpty()) return
        run(all.size, undoing = true) { onProgress ->
            val outcome = tagger.undo(all.asReversed(), onProgress) { !stopped }
            val back = outcome.done.toSet()
            wayBack = all.filter { it !in back }
            val still = wayBack.mapTo(HashSet()) { it.path }
            val restored = back.mapTo(HashSet()) { it.path } - still
            done -= restored
            TagRun.Undone(
                done = restored.size,
                // A photo changed twice fails twice.
                failed = outcome.failed.distinctBy { (photo, _) -> photo.path }
                    .map { (photo, reason) -> photo.path.substringAfterLast('/') to reason },
                rest = still.size,
                touched = back.mapTo(HashSet()) { it.path },
            )
        }
    }

    private fun run(total: Int, undoing: Boolean, work: suspend ((Int) -> Unit) -> TagRun) {
        if (state.value is TagRun.Running) return
        stopped = false
        mutableState.value = TagRun.Running(0, total, undoing)
        scope.launch { mutableState.value = work { mutableState.value = TagRun.Running(it, total, undoing) } }
    }

    /** Stops after the photo being changed. */
    fun stop() {
        stopped = true
    }

    /** Back to the screen for the photos that are left, with the way back kept. */
    fun goOn() {
        if (state.value !is TagRun.Running) {
            mutableState.value = TagRun.Idle(open = wayBack.distinctBy { it.path }.size)
        }
    }

    /** The result was read, and with it goes the way back. */
    fun close() {
        if (state.value is TagRun.Running) return
        done.clear()
        wayBack = emptyList()
        mutableState.value = TagRun.Idle()
    }
}
