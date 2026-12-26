package org.rafee_m.photo.feature.dedup.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.data.HashCache
import org.rafee_m.photo.core.data.written
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.DedupSettingsStore

/**
 * Holds Settings → Find Duplicates: the stored options (from [initial], the app's loaded copy), the number of files
 * with saved results, one write per change, Clear and Reset. Writes are not cancelled by leaving the screen.
 */
class DedupSettingsViewModel(
    private val store: DedupSettingsStore,
    private val hashes: HashCache,
    initial: DedupConfig?,
) : ViewModel() {
    val config: StateFlow<DedupConfig?> =
        store.config.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initial)

    val savedCount: StateFlow<Int?> =
        hashes.count.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val searchLocations: StateFlow<List<String>?> =
        store.searchLocations.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun change(transform: (DedupConfig) -> DedupConfig) = write { store.update(transform) }

    fun reset() = write { store.reset() }

    fun clearSaved() = write { hashes.clear() }

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { withContext(NonCancellable) { written(block) } }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
