package org.rafee_m.photo.feature.organizer.swipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.rafee_m.photo.core.data.LiveSession
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.SessionEngine
import org.rafee_m.photo.core.session.SessionItem

/** What the swipe screen shows. */
data class SwipeState(
    val name: String,
    /** The card on top; null when every item is decided. */
    val current: SessionItem?,
    /** Next cards, in the order they will appear (first = the one under the top card). */
    val upcoming: List<SessionItem>,
    val total: Int,
    val undecided: Int,
    val kept: Int,
    val deleted: Int,
    val moved: Int,
    val canUndo: Boolean,
)

/** Loading: the session is being opened. Missing: it no longer exists. */
sealed interface SwipeScreenState {
    data object Loading : SwipeScreenState

    data object Missing : SwipeScreenState

    data class Ready(val state: SwipeState) : SwipeScreenState
}

/**
 * Drives one session's swipe screen through the shared [LiveSession]: every action is an in-memory change
 * (instant), saved in batches by the live session.
 */
class SwipeViewModel(
    private val sessions: LiveSessions,
    private val sessionId: Long,
    private val preloadCount: Int,
) : ViewModel() {
    private val mutableState = MutableStateFlow<SwipeScreenState>(SwipeScreenState.Loading)
    val state: StateFlow<SwipeScreenState> = mutableState.asStateFlow()
    private var live: LiveSession? = null

    init {
        viewModelScope.launch {
            val session = sessions.acquire(sessionId)
            if (session == null) {
                mutableState.value = SwipeScreenState.Missing
                return@launch
            }
            live = session
            // Redraw on every change, including changes made from the review screen.
            session.revision.collect { mutableState.value = SwipeScreenState.Ready(snapshot(session)) }
        }
    }

    fun keep() = act { decide(Decision.KEEP) }

    fun delete() = act { decide(Decision.DELETE) }

    fun skip() = act { skip() }

    fun undo() = act { undo() }

    private fun act(change: SessionEngine.() -> Boolean) {
        live?.edit(change)
    }

    override fun onCleared() {
        live?.let(sessions::release)
    }

    private fun snapshot(session: LiveSession): SwipeState {
        val engine = session.engine
        val totals = engine.totals
        return SwipeState(
            name = session.info.setup.name,
            current = engine.current,
            upcoming = engine.upcoming(preloadCount + 1),
            total = engine.size,
            undecided = totals.count(Decision.UNDECIDED),
            kept = totals.count(Decision.KEEP),
            deleted = totals.count(Decision.DELETE),
            moved = totals.count(Decision.MOVE),
            canUndo = engine.canUndo,
        )
    }
}
