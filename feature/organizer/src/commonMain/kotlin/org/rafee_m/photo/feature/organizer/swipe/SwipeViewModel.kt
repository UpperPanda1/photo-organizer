package org.rafee_m.photo.feature.organizer.swipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.rafee_m.photo.core.data.FolderStore
import org.rafee_m.photo.core.data.LiveSession
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.written
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.SessionEngine
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.SwiperLimits
import org.rafee_m.photo.feature.organizer.folders.FolderBrowser
import kotlin.random.Random

/** One thumbnail in the preview strip: an item, where it is in the session, and whether it is the current one. */
data class StripItem(val index: Int, val item: SessionItem, val isCurrent: Boolean)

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
    /** False when no other item is undecided: a skip would change nothing (the card must stay). */
    val canSkip: Boolean = true,
    /** Thumbnails around the current item, in session order. */
    val strip: List<StripItem> = emptyList(),
    val sort: SortChoice = SortChoice.NEWEST,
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
@Suppress("TooManyFunctions") // One function per user action on the screen.
class SwipeViewModel(
    private val sessions: LiveSessions,
    private val folderStore: FolderStore,
    library: MediaLibrary,
    private val sessionId: Long,
) : ViewModel() {
    private val mutableState = MutableStateFlow<SwipeScreenState>(SwipeScreenState.Loading)
    val state: StateFlow<SwipeScreenState> = mutableState.asStateFlow()
    private var live: LiveSession? = null

    /** This session's target folders, in tray order. */
    val folders: StateFlow<List<TargetFolder>> =
        folderStore.sessionFolders(sessionId).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            emptyList(),
        )

    /** Browsing for the "add folder" dialog. */
    val folderBrowser = FolderBrowser(library, viewModelScope)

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

    /** The decision a swipe or button gave ([SwipeOutcome.NONE]: nothing). */
    fun decide(outcome: SwipeOutcome) = when (outcome) {
        SwipeOutcome.KEEP -> keep()
        SwipeOutcome.DELETE -> delete()
        SwipeOutcome.SKIP -> skip()
        SwipeOutcome.UNDO -> undo()
        SwipeOutcome.NONE -> Unit
    }

    /** Makes the item at [index] current (tap in the preview strip); a decided one is reopened to change it. */
    fun jumpTo(index: Int) = act { jumpTo(index) }

    /** Re-orders the undecided items. A new random order gets a new seed; other orders ignore it. */
    fun changeSort(choice: SortChoice) {
        val session = live ?: return
        session.changeSort(choice.order, seed = Random.nextLong())
    }

    /** Keep the current photo and move it into [folderId] when the session is applied. */
    fun move(folderId: Long) = act { decide(Decision.MOVE, folderId) }

    /** Adds folders (from the folder picker) to the end of this session's tray, in order; not to other sessions. */
    fun addFolders(paths: List<String>) {
        viewModelScope.launch { written { paths.forEach { folderStore.addToSession(sessionId, it) } } }
    }

    /** Saves this session's folders in the new order [folderIds] (a folder dragged to a new place). */
    fun reorderFolders(folderIds: List<Long>) {
        viewModelScope.launch { written { folderStore.setSessionFolders(sessionId, folderIds) } }
    }

    /** How many photos of this session are set to move into [folderId] (asked before removing it). */
    fun pendingMovesTo(folderId: Long): Int = live?.engine?.movesTo(folderId) ?: 0

    /** Takes [folderId] out of this session's tray; photos set to move into it become undecided again. */
    fun removeFolder(folderId: Long) {
        live?.edit { undecideMovesTo(folderId) }
        viewModelScope.launch { written { folderStore.removeFromSession(sessionId, folderId) } }
    }

    private fun act(change: SessionEngine.() -> Boolean) {
        live?.edit(change)
    }

    override fun onCleared() {
        live?.let(sessions::release)
    }

    private fun snapshot(session: LiveSession): SwipeState {
        val engine = session.engine
        val totals = engine.totals
        val upcoming = engine.upcoming(LOOKAHEAD)
        return SwipeState(
            name = session.info.setup.name,
            current = engine.current,
            upcoming = upcoming,
            total = engine.size,
            undecided = totals.count(Decision.UNDECIDED),
            kept = totals.count(Decision.KEEP),
            deleted = totals.count(Decision.DELETE),
            moved = totals.count(Decision.MOVE),
            canUndo = engine.canUndo,
            // The same condition as SessionEngine.skip(): a reopened photo can always be made undecided.
            canSkip = engine.isRevisiting || upcoming.isNotEmpty(),
            strip = strip(engine),
            sort = SortChoice.of(session.info.setup.sort),
        )
    }

    /**
     * A window of [STRIP_SIZE] items around the current one; cost is the window size, not the session size. Near
     * either end of the session the window shifts inwards instead of shrinking, so the strip always holds more than
     * fits on screen and can be scrolled both ways (a shrunken window at the last photo could not be scrolled).
     * A finished session shows its last items, none of them current, so any can still be reopened.
     */
    private fun strip(engine: SessionEngine): List<StripItem> {
        if (engine.size == 0) return emptyList()
        val from = (engine.cursor - STRIP_BEFORE).coerceAtMost(engine.size - STRIP_SIZE).coerceAtLeast(0)
        val to = (from + STRIP_SIZE - 1).coerceAtMost(engine.size - 1)
        return (from..to).map { StripItem(it, engine.itemAt(it), it == engine.cursor) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val STRIP_BEFORE = 12
        const val STRIP_SIZE = 25

        /**
         * The card under the top one plus the most the preload setting allows: the screen preloads as many as the
         * current setting asks, so a change in Settings applies without reopening the session.
         */
        val LOOKAHEAD = SwiperLimits.preloadCount.last + 1
    }
}
