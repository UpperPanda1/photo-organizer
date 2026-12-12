package org.rafee_m.photo.feature.dedup.locations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rafee_m.photo.feature.dedup.DedupSettingsStore

/**
 * Holds Settings → Find Duplicates → Predefined search locations: the folders in their order (null until read).
 * Adding (at the end), removing and reordering are each one write of the stored list, one after another in the order
 * made; writes are not cancelled by leaving the screen.
 */
class SearchLocationsViewModel(private val store: DedupSettingsStore) : ViewModel() {
    val locations: StateFlow<List<String>?> =
        store.searchLocations.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /** Adds the picked folders at the end, in order; ones already there stay put (the store keeps each once). */
    fun add(paths: List<String>) = write { current -> current + paths }

    fun remove(path: String) = write { it - path }

    /** The order [paths] (a drag); ignored if the list changed meanwhile, so a removed folder never returns. */
    fun reorder(paths: List<String>) = write { current -> if (paths.toSet() == current.toSet()) paths else current }

    /** Changes are written one after another, in the order made (a fair lock), not in a race for the file. */
    private val writing = Mutex()

    private fun write(transform: (List<String>) -> List<String>) {
        viewModelScope.launch {
            withContext(NonCancellable) { writing.withLock { store.updateSearchLocations(transform) } }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
