package org.rafee_m.photo.feature.batch.rename

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.batch.NamePattern
import org.rafee_m.photo.core.batch.PatternResult
import org.rafee_m.photo.core.batch.RenameBatch
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.RenamePlan
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.batch.BatchDependencies
import org.rafee_m.photo.feature.batch.RenameRun
import org.rafee_m.photo.feature.batch.RenameRunner

/**
 * The files picked to rename, the user's choices, and a preview that follows every change of them. Photos are opened
 * only once a choice needs it, and only once each. A rename does exactly what the preview shows.
 */
@Suppress("TooManyFunctions") // One function per user action on the screen.
class RenameViewModel(
    private val deps: BatchDependencies,
    sources: List<String>,
    mediaTypes: Set<MediaType>,
) : ViewModel() {
    private val mutableState = MutableStateFlow(RenameState())
    val state: StateFlow<RenameState> = mutableState.asStateFlow()

    val recent: StateFlow<List<String>> =
        deps.settings.recent.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val runner = RenameRunner(deps.renamer, viewModelScope)
    val run: StateFlow<RenameRun> = runner.state

    private var listed = Listed()

    /** What the preview shows. */
    private var planned: Pair<RenameBatch, RenamePlan>? = null

    init {
        viewModelScope.launch {
            val last = deps.settings.last()
            mutableState.update { it.copy(form = last) }
            setFiles(deps.library.photos(sources, mediaTypes))
            state.map { Triple(it.form, it.version, it.leftOut) }.distinctUntilChanged()
                .collectLatest { (form, version, leftOut) ->
                    if (form != null && version > 0) showNewNames(form, version, leftOut)
                }
        }
        viewModelScope.launch {
            run.collect { run ->
                when (run) {
                    RenameRun.Outdated -> {
                        readAgain()
                        mutableState.update { it.copy(filesChanged = true) }
                        runner.close()
                    }
                    // The files have their first names again, so another try starts from the same list.
                    is RenameRun.Undone -> readAgain()
                    else -> Unit
                }
            }
        }
    }

    fun change(transform: (RenameForm) -> RenameForm) {
        mutableState.update { it.copy(form = it.form?.let(transform), filesChanged = false) }
        deps.settings.unused = state.value.form
    }

    /** Leaves the file at [path] out with all that belongs to it, or takes them in again. */
    fun toggle(path: String) {
        val together = planned?.first?.togetherWith(path).orEmpty() + path
        mutableState.update {
            val leftOut = if (path in it.leftOut) it.leftOut - together else it.leftOut + together
            it.copy(leftOut = leftOut, filesChanged = false)
        }
    }

    /** Renames as the preview shows. Does nothing while the preview is not up to date. */
    fun rename() {
        val current = state.value
        val form = current.form
        val (batch, plan) = planned ?: return
        if (form == null || !current.canRename) return
        deps.settings.unused = null
        viewModelScope.launch { withContext(NonCancellable) { deps.settings.used(form) } }
        mutableState.update { it.copy(filesChanged = false) }
        runner.start(batch, plan)
    }

    fun stop() = runner.stop()

    fun resume() = runner.resume()

    fun undo() = runner.undo()

    fun closeResult() = runner.close()

    /** What [pattern] alone would make of the first file; null when it is not valid or leaves nothing. */
    fun sample(pattern: String): String? {
        val file = state.value.preview?.first?.file ?: listed.files.firstOrNull()
        return file?.let { sampleName(pattern, it, deps.library::phoneTime) }
    }

    private suspend fun readAgain() = setFiles(deps.library.asStored(listed.files))

    private suspend fun setFiles(files: List<RenameFile>) {
        listed = listed.with(files, deps.library.namesAround(files))
        val folders = files.mapTo(HashSet()) { it.folder }.size
        mutableState.update { it.copy(version = it.version + 1, files = files.size, folders = folders) }
    }

    /** Runs one at a time; a newer form cancels it between two reads, and what was read is kept. */
    private suspend fun showNewNames(form: RenameForm, version: Int, leftOut: Set<String>) {
        val pattern = (NamePattern.parse(form.pattern) as? PatternResult.Valid)?.pattern
        mutableState.update { it.copy(reading = null) }
        if (pattern == null) return
        val rule = form.toRule(pattern)
        val list = listed
        list.open(deps.library, rule) { reading -> mutableState.update { it.copy(reading = reading) } }
        val (batch, plan, preview) = withContext(Dispatchers.Default) {
            val batch = list.batch(deps.library::phoneTime)
            val plan = batch.plan(rule, leftOut)
            // What belongs together can turn out only now, by the dates just read; and files can be gone.
            val allLeftOut = plan.items.filter { it.leftOut }.mapTo(HashSet()) { it.file.path }
            Triple(batch, plan, Preview(form, version, plan.items, plan.renamed, allLeftOut))
        }
        planned = batch to plan
        mutableState.update {
            it.copy(preview = preview, leftOut = if (it.leftOut == leftOut) preview.leftOut else it.leftOut)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
