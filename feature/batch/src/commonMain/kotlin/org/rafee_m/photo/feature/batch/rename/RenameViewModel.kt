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
import org.rafee_m.photo.core.batch.PhotoTime
import org.rafee_m.photo.core.batch.RenameBatch
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.RenameNote
import org.rafee_m.photo.core.batch.RenamePlan
import org.rafee_m.photo.core.batch.RenameRule
import org.rafee_m.photo.core.batch.needsCameraData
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

    private var listed = Listed(emptyList(), emptyMap(), HashMap())

    /** What the preview shows. */
    private var planned: Pair<RenameBatch, RenamePlan>? = null

    init {
        viewModelScope.launch {
            val last = deps.settings.last()
            mutableState.update { it.copy(form = last) }
            setFiles(deps.library.photos(sources, mediaTypes))
            state.map { it.form to it.version }.distinctUntilChanged().collectLatest { (form, version) ->
                if (form != null && version > 0) showNewNames(form, version)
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
        val file = state.value.preview?.items?.firstOrNull()?.file ?: listed.files.firstOrNull()
        val parsed = NamePattern.parse(pattern) as? PatternResult.Valid
        if (file == null || parsed == null) return null
        val item = RenameBatch(listOf(file), emptyMap(), deps.library::phoneTime).plan(RenameRule(parsed.pattern))
            .items.single()
        return item.newName.substringBeforeLast('.').takeIf { RenameNote.EMPTY_NAME !in item.notes }
    }

    private suspend fun readAgain() = setFiles(deps.library.asStored(listed.files))

    private suspend fun setFiles(files: List<RenameFile>) {
        val names = deps.library.namesAround(files)
        val before = listed.files.associateByTo(HashMap()) { it.path }
        // One that was edited since has to be opened again.
        val opened = listed.opened.filterTo(HashMap()) { (path, _) -> path in before }
        files.forEach { if (it != before[it.path]) opened -= it.path }
        listed = Listed(files, names, opened)
        val folders = files.mapTo(HashSet()) { it.folder }.size
        mutableState.update { it.copy(version = it.version + 1, files = files.size, folders = folders) }
    }

    /** Runs one at a time; a newer form cancels it between two reads, and what was read is kept. */
    private suspend fun showNewNames(form: RenameForm, version: Int) {
        val pattern = (NamePattern.parse(form.pattern) as? PatternResult.Valid)?.pattern
        mutableState.update { it.copy(reading = null) }
        if (pattern == null) return
        val rule = form.toRule(pattern)
        val list = listed
        openWhereNeeded(list, rule)
        val (batch, plan, preview) = withContext(Dispatchers.Default) {
            val batch = list.batch(deps.library::phoneTime)
            val plan = batch.plan(rule)
            Triple(batch, plan, Preview(form, version, plan.items, plan.renamed))
        }
        planned = batch to plan
        mutableState.update { it.copy(preview = preview) }
    }

    private suspend fun openWhereNeeded(list: Listed, rule: RenameRule) {
        val closed = withContext(Dispatchers.Default) {
            list.files.filter { it.path !in list.opened && rule.needsCameraData(it) }
        }
        var done = 0
        for (part in closed.chunked(FILES_PER_READ)) {
            mutableState.update { it.copy(reading = Reading(done, closed.size)) }
            deps.library.withCameraData(part).forEach { list.opened[it.path] = it }
            done += part.size
        }
        mutableState.update { it.copy(reading = null) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L

        /** Photos opened between two looks at whether the user changed something. */
        const val FILES_PER_READ = 64
    }
}

/**
 * One list of files and what is around them. [opened]: those that were opened, with what was in them, by path; only
 * the preview's coroutine adds to it.
 */
private class Listed(
    val files: List<RenameFile>,
    val names: Map<String, List<String>>,
    val opened: HashMap<String, RenameFile>,
) {
    private var made: RenameBatch? = null
    private var openedWhenMade = 0

    /** The batch of these files with everything known by now; kept until more files were opened. */
    fun batch(phoneTime: (Long) -> PhotoTime): RenameBatch {
        val current = made?.takeIf { openedWhenMade == opened.size }
        return current ?: RenameBatch(files.map { opened[it.path] ?: it }, names, phoneTime).also {
            made = it
            openedWhenMade = opened.size
        }
    }
}
