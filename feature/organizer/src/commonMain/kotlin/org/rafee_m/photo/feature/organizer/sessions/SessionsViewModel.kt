package org.rafee_m.photo.feature.organizer.sessions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.rafee_m.photo.core.data.SessionStore
import org.rafee_m.photo.core.data.written
import org.rafee_m.photo.core.session.SessionInfo

/** The saved sessions. Null until the first load. Stops listening five seconds after the screen goes away. */
class SessionsViewModel(private val store: SessionStore) : ViewModel() {
    val sessions: StateFlow<List<SessionInfo>?> =
        store.sessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun rename(id: Long, name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) viewModelScope.launch { written { store.rename(id, trimmed) } }
    }

    fun delete(id: Long) {
        viewModelScope.launch { written { store.delete(id) } }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
