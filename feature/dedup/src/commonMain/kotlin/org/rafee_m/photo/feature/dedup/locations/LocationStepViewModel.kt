package org.rafee_m.photo.feature.dedup.locations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rafee_m.photo.feature.dedup.DedupSettingsStore

/**
 * The new scan's step after the picker: the predefined search locations (they flow in from Settings), ticked for this
 * scan, changed here and stored only by [save]. [picked] is what the picker handed over (may be nothing).
 */
class LocationStepViewModel(private val store: DedupSettingsStore, val picked: List<String>) : ViewModel() {
    private val mutableState = MutableStateFlow(LocationStepState())
    val state: StateFlow<LocationStepState> = mutableState.asStateFlow()

    /** The scan is being created: the button waits. */
    private val mutableStarting = MutableStateFlow(false)
    val starting: StateFlow<Boolean> = mutableStarting.asStateFlow()

    init {
        viewModelScope.launch {
            store.searchLocations.collect { stored -> mutableState.update { it.withStored(stored) } }
        }
    }

    fun toggle(path: String) = mutableState.update { it.toggle(path) }

    fun remove(path: String) = mutableState.update { it.remove(path) }

    fun tickAll(ticked: Boolean) = mutableState.update { it.tickAll(ticked) }

    /** Folders from the folder picker join the list, ticked (stored only with Save). */
    fun add(paths: List<String>) = mutableState.update { it.add(paths) }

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

    /** Hands the scan's name and what it checks to [onStart], once; nothing happens with nothing to check. */
    fun start(onStart: (name: String, sources: List<String>) -> Unit) {
        val sources = state.value.sources(picked)
        if (sources.isEmpty() || mutableStarting.value) return
        mutableStarting.value = true
        onStart(scanName(sources), sources)
    }
}
