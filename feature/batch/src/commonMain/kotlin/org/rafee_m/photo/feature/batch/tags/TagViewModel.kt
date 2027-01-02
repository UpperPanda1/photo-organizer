package org.rafee_m.photo.feature.batch.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.tagsIn
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.batch.BatchDependencies

/** The photos picked, the tags on them, and the user's choices. A run does exactly what the screen shows. */
@Suppress("TooManyFunctions") // One function per user action on the screen.
class TagViewModel(
    private val deps: BatchDependencies,
    sources: List<String>,
    mediaTypes: Set<MediaType>,
) : ViewModel() {
    private val mutableState = MutableStateFlow(TagState())
    val state: StateFlow<TagState> = mutableState.asStateFlow()

    /** Tags used before, newest first. */
    val recent: StateFlow<List<String>> = deps.tags.settings.recent
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val runner = TagRunner(deps.tags.tagger, viewModelScope)
    val run: StateFlow<TagRun> = runner.state
    private val reading = Mutex()

    /** The photos left out before the rest was gone on with. */
    private var leftOutAtFirst: Set<String>? = null

    init {
        viewModelScope.launch {
            val form = deps.tags.settings.last()
            // The field can have reported what stands in it before.
            mutableState.update { it.copy(form = form.copy(typed = it.form?.typed.orEmpty())) }
            val photos = deps.library.photos(sources, mediaTypes)
                .sortedWith(compareBy({ it.folder.lowercase() }, { it.name.lowercase() }))
            changePicked { it.copy(photos = photos) }
            lookInto(photos)
        }
        // Each on its own, one after the other: a result that comes while photos are still read must not be missed.
        viewModelScope.launch {
            run.collect { if (it is TagRun.Ended) launch { reading.withLock { readAgain(it.touched) } } }
        }
    }

    private fun change(transform: TagState.(TagForm) -> TagForm) =
        mutableState.update { it.copy(form = it.transform(it.form ?: TagForm())) }

    private fun changePicked(transform: (PickedPhotos) -> PickedPhotos) =
        mutableState.update { it.copy(picked = transform(it.picked)) }

    /** [text] stands in the field now. */
    fun type(text: String) = change { it.copy(typed = text) }

    /** Adds the tags in [text]; one that is on the photos already, as they spell it. */
    fun add(text: String) = change { it.adding(tagsIn(text).map(::spelled)) }

    fun tap(chip: TagChip) = change { it.tapped(chip) }

    fun keepDate(on: Boolean) = change { it.copy(keepDate = on) }

    /** Leaves the photo at [path] out, or takes it in again. */
    fun toggle(path: String) = changePicked {
        it.copy(leftOut = if (path in it.leftOut) it.leftOut - path else it.leftOut + path)
    }

    /** Changes the tags as the screen shows. Does nothing while that is not worked out. */
    fun start() {
        val current = state.value
        val form = current.form
        if (form == null || !current.canStart) return
        viewModelScope.launch {
            withContext(NonCancellable) { deps.tags.settings.used(current.edit.add, form.keepDate) }
        }
        runner.start(current.affected, current.edit, form.keepDate)
    }

    fun stop() = runner.stop()

    fun undo() = runner.undo()

    /** After an undo of all, another try is for all the photos again, not only for the rest. */
    fun closeResult() {
        val before = leftOutAtFirst
        if (before != null && run.value is TagRun.Undone) changePicked { it.copy(leftOut = before) }
        leftOutAtFirst = null
        runner.close()
    }

    /** Back to the screen with only the photos that were not done. */
    fun continueWithRest() {
        val rest = (run.value as? TagRun.Finished)?.rest ?: return
        if (leftOutAtFirst == null) leftOutAtFirst = state.value.picked.leftOut
        changePicked { picked ->
            picked.copy(leftOut = picked.photos.orEmpty().map { it.path }.filterTo(HashSet()) { it !in rest })
        }
        runner.goOn()
    }

    private suspend fun lookInto(photos: List<RenameFile>) {
        for (part in photos.chunked(FILES_PER_LOOK)) {
            val looks = deps.tags.files.tags(part)
            changePicked { it.copy(looks = it.looks + part.map { file -> file.path }.zip(looks)) }
        }
    }

    /** After a run. The [touched] photos are read whatever their size and date say: both can be as before. */
    private suspend fun readAgain(touched: Set<String>) {
        val before = state.value.picked.photos.orEmpty()
        val now = deps.library.asStored(before)
        val known = before.toHashSet()
        val changed = now.filter { it !in known || it.path in touched }
        val there = now.mapTo(HashSet()) { it.path }
        val old = before.map { it.path }.filter { it !in there } + changed.map { it.path }
        changePicked { it.copy(photos = now, looks = it.looks - old.toSet()) }
        lookInto(changed)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val FILES_PER_LOOK = 64
    }
}
