package org.rafee_m.photo.feature.organizer.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.rafee_m.photo.core.data.FolderStore
import org.rafee_m.photo.core.data.LiveSession
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.SessionEngine
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.TargetFolder

/** An item and its place in the session (needed to change its decision). */
data class ReviewItem(val index: Int, val item: SessionItem)

/** One group on the review screen. [folder] is set for the per-folder groups of moves. */
data class ReviewSection(
    val decision: Decision,
    val items: List<ReviewItem>,
    val bytes: Long,
    val folder: TargetFolder? = null,
)

data class ReviewState(
    val name: String,
    /** Delete, then one section per target folder, then keep, then undecided; empty sections left out. */
    val sections: List<ReviewSection>,
    val folders: List<TargetFolder>,
    val deleteCount: Int,
    val moveCount: Int,
    val freedBytes: Long,
) {
    val hasWork: Boolean get() = deleteCount + moveCount > 0
}

/** Loading, missing, or ready, like the swipe screen. */
sealed interface ReviewScreenState {
    data object Loading : ReviewScreenState

    data object Missing : ReviewScreenState

    data class Ready(val state: ReviewState) : ReviewScreenState
}

/** Every decision of a session, grouped, through the same [LiveSession] the swipe screen uses. */
class ReviewViewModel(
    private val sessions: LiveSessions,
    folderStore: FolderStore,
    sessionId: Long,
) : ViewModel() {
    private val mutableState = MutableStateFlow<ReviewScreenState>(ReviewScreenState.Loading)
    val state: StateFlow<ReviewScreenState> = mutableState.asStateFlow()
    private var live: LiveSession? = null

    init {
        viewModelScope.launch {
            val session = sessions.acquire(sessionId)
            if (session == null) {
                mutableState.value = ReviewScreenState.Missing
                return@launch
            }
            live = session
            // Regroup on every change (here or on the swipe screen) and when folders change.
            combine(session.revision, folderStore.folders) { _, folders -> group(session, folders) }
                .collect { mutableState.value = ReviewScreenState.Ready(it) }
        }
    }

    /** Changes one item's decision; [folderId] is needed for [Decision.MOVE]. */
    fun change(index: Int, decision: Decision, folderId: Long? = null) {
        live?.edit { setDecision(index, decision, folderId) }
    }

    override fun onCleared() {
        live?.let(sessions::release)
    }
}

/** One pass over the session: O(items). */
internal fun group(session: LiveSession, folders: List<TargetFolder>): ReviewState {
    val engine: SessionEngine = session.engine
    val byDecision = Decision.entries.associateWith { mutableListOf<ReviewItem>() }
    val byFolder = LinkedHashMap<Long, MutableList<ReviewItem>>()
    for (index in 0 until engine.size) {
        val item = engine.itemAt(index)
        val entry = ReviewItem(index, item)
        if (item.decision == Decision.MOVE) {
            byFolder.getOrPut(item.targetFolderId ?: UNKNOWN_FOLDER) { mutableListOf() } += entry
        } else {
            byDecision.getValue(item.decision) += entry
        }
    }
    val known = folders.associateBy { it.id }
    fun section(decision: Decision, items: List<ReviewItem>, folder: TargetFolder? = null) =
        ReviewSection(decision, items, items.sumOf { it.item.sizeBytes }, folder)
    val sections = buildList {
        add(section(Decision.DELETE, byDecision.getValue(Decision.DELETE)))
        // Moves in tray order; a folder that no longer exists comes last.
        folders.forEach { folder -> byFolder[folder.id]?.let { add(section(Decision.MOVE, it, folder)) } }
        byFolder.filterKeys { it !in known }.values.forEach { add(section(Decision.MOVE, it)) }
        add(section(Decision.KEEP, byDecision.getValue(Decision.KEEP)))
        add(section(Decision.UNDECIDED, byDecision.getValue(Decision.UNDECIDED)))
    }.filter { it.items.isNotEmpty() }
    val totals = engine.totals
    return ReviewState(
        name = session.info.setup.name,
        sections = sections,
        folders = folders,
        deleteCount = totals.count(Decision.DELETE),
        moveCount = totals.count(Decision.MOVE),
        freedBytes = totals.bytes(Decision.DELETE),
    )
}

private const val UNKNOWN_FOLDER = -1L
