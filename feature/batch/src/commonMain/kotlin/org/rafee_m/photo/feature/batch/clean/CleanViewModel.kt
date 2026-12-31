package org.rafee_m.photo.feature.batch.clean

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
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.data.CleanJob
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.batch.BatchDependencies
import org.rafee_m.photo.feature.batch.rename.Listed
import org.rafee_m.photo.feature.batch.rename.RenameForm
import org.rafee_m.photo.feature.batch.rename.sampleName

/**
 * The photos picked, what each holds, the user's choices, and the names of the copies, which follow every change. A
 * clean does exactly what the screen shows.
 */
@Suppress("TooManyFunctions") // One function per user action on the screen.
class CleanViewModel(
    private val deps: BatchDependencies,
    sources: List<String>,
    mediaTypes: Set<MediaType>,
) : ViewModel() {
    private val mutableState = MutableStateFlow(CleanState())
    val state: StateFlow<CleanState> = mutableState.asStateFlow()

    val recent: StateFlow<List<String>> =
        deps.settings.recent.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val runner = CleanRunner(deps.clean.cleaner, viewModelScope)
    val run: StateFlow<CleanRun> = runner.state
    private var listed = Listed()

    init {
        viewModelScope.launch {
            val (form, names) = deps.clean.settings.last()
            mutableState.update { it.copy(form = form, nameForm = names) }
            val photos = deps.library.photos(sources, mediaTypes)
                .sortedWith(compareBy({ it.folder.lowercase() }, { it.name.lowercase() }))
            mutableState.update { it.copy(photos = photos, version = 1) }
            lookInto(photos)
        }
        viewModelScope.launch {
            state.map { it.namesFor }.distinctUntilChanged().collectLatest { if (it != null) nameCopies(it) }
        }
        viewModelScope.launch { run.collect { if (it is CleanRun.Finished) readAgain() } }
    }

    fun change(transform: (CleanForm) -> CleanForm) =
        mutableState.update { it.copy(form = it.form?.let(transform)) }

    fun changeNames(transform: (RenameForm) -> RenameForm) =
        mutableState.update { it.copy(nameForm = transform(it.nameForm)) }

    /** Leaves the photo at [path] out, or takes it in again. */
    fun toggle(path: String) = mutableState.update {
        it.copy(leftOut = if (path in it.leftOut) it.leftOut - path else it.leftOut + path)
    }

    /** Cleans as the screen shows. Does nothing while that is not worked out. */
    fun clean() {
        val current = state.value
        val form = current.form
        if (form == null || !current.canStart) return
        val jobs = if (form.saveAs == SaveAs.REPLACE) {
            current.affected.map { CleanJob(it, copy = null) }
        } else {
            current.plan?.items.orEmpty().map { CleanJob(it.file, "${form.targetOf(it.file.folder)}/${it.newName}") }
        }
        viewModelScope.launch { withContext(NonCancellable) { deps.clean.settings.used(form, current.nameForm) } }
        runner.start(jobs, form.choice, form.keepDate)
    }

    fun stop() = runner.stop()

    fun closeResult() = runner.close()

    /** Back to the screen with only the photos that were not done. */
    fun continueWithRest() {
        val rest = (run.value as? CleanRun.Finished)?.rest ?: return
        mutableState.update { state ->
            state.copy(leftOut = state.photos.orEmpty().map { it.path }.filterTo(HashSet()) { it !in rest })
        }
        runner.close()
    }

    /** What [pattern] alone would make of the first photo; null when it is not valid or leaves nothing. */
    fun sample(pattern: String): String? {
        val file = state.value.plan?.items?.firstOrNull()?.file ?: listed.files.firstOrNull()
        return file?.let { sampleName(pattern, it, deps.library::phoneTime) }
    }

    private suspend fun lookInto(photos: List<RenameFile>) {
        for (part in photos.chunked(FILES_PER_LOOK)) {
            val looks = deps.clean.files.look(part)
            mutableState.update { it.copy(looks = it.looks + part.map { file -> file.path }.zip(looks)) }
        }
    }

    /** After a run: originals have changed, or their folder and that of the copies hold new names. */
    private suspend fun readAgain() {
        val before = state.value.photos.orEmpty()
        val now = deps.library.asStored(before)
        val known = before.toHashSet()
        val changed = now.filter { it !in known }
        val there = now.mapTo(HashSet()) { it.path }
        val old = before.map { it.path }.filter { it !in there } + changed.map { it.path }
        mutableState.update { it.copy(photos = now, looks = it.looks - old.toSet(), version = it.version + 1) }
        lookInto(changed)
    }

    /** Runs one at a time; a newer choice cancels it between two reads, and what was read is kept. */
    private suspend fun nameCopies(wanted: NamesFor) {
        val current = state.value
        val form = current.form
        val pattern = (NamePattern.parse(wanted.names.pattern) as? PatternResult.Valid)?.pattern
        mutableState.update { it.copy(reading = null) }
        if (form == null || pattern == null) return
        val rule = wanted.names.toRule(pattern)
        val targets = current.chosen.mapTo(LinkedHashSet()) { form.targetOf(it.folder) }
        val list = listed.with(current.chosen, deps.library.namesIn(targets), form::targetOf)
        listed = list
        list.open(deps.library, rule) { reading -> mutableState.update { it.copy(reading = reading) } }
        val plan = withContext(Dispatchers.Default) {
            CopyPlan(wanted, list.batch(deps.library::phoneTime).plan(rule).items)
        }
        mutableState.update { it.copy(plan = plan) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val FILES_PER_LOOK = 64
    }
}
