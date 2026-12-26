package org.rafee_m.photo.feature.dedup.sessions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.data.DedupSessionInfo
import org.rafee_m.photo.core.data.DedupStore
import org.rafee_m.photo.core.data.written

/** The deduplicator's sessions, most recently used first (null until read), renamed and deleted from the list. */
class DedupSessionsViewModel(private val store: DedupStore) : ViewModel() {
    val sessions: StateFlow<List<DedupSessionInfo>?> =
        store.sessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun rename(id: Long, name: String) = write { store.rename(id, name.trim()) }

    fun delete(id: Long) = write { store.delete(id) }

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { withContext(NonCancellable) { written(block) } }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
