package org.rafee_m.photo.feature.dedup.locations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.data.FolderCheck
import org.rafee_m.photo.feature.dedup.DedupSettingsStore

/**
 * The new scan's step after the picker: the predefined search locations (they flow in from Settings), ticked for this
 * scan, changed here and stored only by [save]. [picked] is what the picker handed over (may be nothing).
 */
class LocationStepViewModel(
    private val store: DedupSettingsStore,
    private val folders: FolderCheck,
    val picked: List<String>,
) : ViewModel() {
    private val mutableState = MutableStateFlow(LocationStepState())
    val state: StateFlow<LocationStepState> = mutableState.asStateFlow()

    /** The scan is being created: the button waits. */
    private val mutableStarting = MutableStateFlow(false)
    val starting: StateFlow<Boolean> = mutableStarting.asStateFlow()

    init {
        viewModelScope.launch {
            store.searchLocations.collect { stored ->
                mutableState.update { it.withStored(stored) }
                look()
            }
        }
    }

    private var looking: Job? = null

    /**
     * Looks which folders are still there and marks the others: after every change of the list, and each time the
     * screen is shown again (a folder may be deleted, or a card put back, in the meantime).
     */
    fun look() {
        looking?.cancel()
        looking = viewModelScope.launch { mark() }
    }

    /** Marks the folders that cannot be searched, and returns them. */
    private suspend fun mark(): Set<String> {
        val problems = folders.problems(state.value.locations.map { it.path })
        mutableState.update { it.withProblems(problems) }
        return problems.keys
    }

    fun toggle(path: String) = mutableState.update { it.toggle(path) }

    fun remove(path: String) = mutableState.update { it.remove(path) }

    fun tickAll(ticked: Boolean) = mutableState.update { it.tickAll(ticked) }

    /** Folders from the folder picker join the list, ticked (stored only with Save). */
    fun add(paths: List<String>) {
        mutableState.update { it.add(paths) }
        look()
    }

    /** Saves are written one after another, in the order made. */
    private val saving = Mutex()

    /** Stores the list as shown (Settings shows the same list). Not cancelled by leaving the screen. */
    fun save() {
        val paths = state.value.locations.map { it.path }
        mutableState.update { it.saved() }
        viewModelScope.launch {
            withContext(NonCancellable) { saving.withLock { store.updateSearchLocations { paths } } }
        }
    }

    /** The scan could not be written down (a full phone): the step stays, to try again. */
    private val mutableNotSaved = MutableStateFlow(false)
    val notSaved: StateFlow<Boolean> = mutableNotSaved.asStateFlow()

    /**
     * Hands the scan's name and what it checks to [onStart], which saves it and says whether that went through; nothing
     * happens with nothing to check, or while it runs. Looks at the folders once more before: with a ticked one gone
     * since, the step stays and shows it, and the next tap starts with the others.
     */
    fun start(onStart: suspend (name: String, sources: List<String>) -> Boolean) {
        if (state.value.sources(picked).isEmpty() || mutableStarting.value) return
        mutableStarting.value = true
        mutableNotSaved.value = false
        viewModelScope.launch {
            val chosen = state.value.locations.filter { it.chosen }.map { it.path }
            looking?.cancel()
            val gone = mark()
            val sources = state.value.sources(picked)
            val ready = sources.isNotEmpty() && chosen.none { it in gone }
            val started = ready && onStart(scanName(sources), sources)
            mutableNotSaved.value = ready && !started
            mutableStarting.value = started // stays on until the results replace the step
        }
    }
}
