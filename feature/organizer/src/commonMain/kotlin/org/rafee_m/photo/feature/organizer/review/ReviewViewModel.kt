package org.rafee_m.photo.feature.organizer.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.data.FailureReason
import org.rafee_m.photo.core.data.FileOperations
import org.rafee_m.photo.core.data.FileResult
import org.rafee_m.photo.core.data.FolderStore
import org.rafee_m.photo.core.data.LiveSession
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.SessionStore
import org.rafee_m.photo.core.data.written
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.SessionEngine
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.core.session.sortedFor
import org.rafee_m.photo.feature.organizer.SortChoice

/** An item and its place in the session (needed to change its decision). */
data class ReviewItem(val index: Int, val item: SessionItem)

/**
 * One group on the review screen. [folder] is set for the per-folder groups of moves. [sort] is the group's own order
 * (null: the session's order).
 */
data class ReviewSection(
    val decision: Decision,
    val items: List<ReviewItem>,
    val bytes: Long,
    val folder: TargetFolder? = null,
    val sort: SortChoice? = null,
)

/** Stable key of a section, for its collapsed state, its sort and its test tag. */
internal fun ReviewSection.key(): String = folder?.let { "move_${it.id}" } ?: decision.name.lowercase()

data class ReviewState(
    val name: String,
    /** Delete, then one section per target folder, then keep, then undecided; empty sections left out. */
    val sections: List<ReviewSection>,
    /** The session's folders, in tray order: what a photo can be moved into here. */
    val folders: List<TargetFolder>,
    val deleteCount: Int,
    val moveCount: Int,
    val freedBytes: Long,
) {
    val hasWork: Boolean get() = deleteCount + moveCount > 0
}

/** One item that could not be applied, and why. It keeps its decision, so Apply can retry it. */
data class ApplyFailure(val item: SessionItem, val reason: FailureReason)

/** Progress of applying the session's decisions to the files. */
sealed interface ApplyState {
    data object Idle : ApplyState

    data class Running(val done: Int, val total: Int) : ApplyState

    /**
     * [stopped]: cancelled before the end; what was not reached is unchanged. [notSaved]: some files are dealt with but
     * still in the session, as the app could not write that down (a full phone); applying again finds them done.
     */
    data class Finished(
        val applied: Int,
        val failures: List<ApplyFailure>,
        val stopped: Boolean,
        val notSaved: Boolean = false,
    ) : ApplyState
}

/** Loading, missing, or ready, like the swipe screen. */
sealed interface ReviewScreenState {
    data object Loading : ReviewScreenState

    data object Missing : ReviewScreenState

    data class Ready(val state: ReviewState) : ReviewScreenState
}

/** Every decision of a session, grouped, through the same [LiveSession] the swipe screen uses. */
@Suppress("TooManyFunctions") // One function per user action on the screen.
class ReviewViewModel(
    private val sessions: LiveSessions,
    folderStore: FolderStore,
    private val store: SessionStore,
    private val files: FileOperations,
    sessionId: Long,
) : ViewModel() {
    private val mutableState = MutableStateFlow<ReviewScreenState>(ReviewScreenState.Loading)
    val state: StateFlow<ReviewScreenState> = mutableState.asStateFlow()
    private var live: LiveSession? = null

    /** Each section's own order, by section key, while this screen is open (missing: the session's order). */
    private val sorts = MutableStateFlow<Map<String, SortChoice>>(emptyMap())

    /**
     * The photos picked for a batch decision, by id (stable while groups and orders change). Kept here, not in the
     * screen's saved state: thousands of ids would not fit there.
     */
    private val mutableSelection = MutableStateFlow<Set<Long>>(emptySet())
    val selection: StateFlow<Set<Long>> = mutableSelection.asStateFlow()

    private val mutableApply = MutableStateFlow<ApplyState>(ApplyState.Idle)
    val apply: StateFlow<ApplyState> = mutableApply.asStateFlow()
    private var applying: Job? = null

    init {
        viewModelScope.launch {
            val session = sessions.acquire(sessionId)
            if (session == null) {
                mutableState.value = ReviewScreenState.Missing
                return@launch
            }
            live = session
            // Regroup on every change (here or on the swipe screen), on folder changes and on a section's new order.
            combine(
                session.revision,
                folderStore.sessionFolders(sessionId),
                folderStore.folders,
                sorts,
            ) { _, own, all, sorts -> group(session, own, all, sorts) }
                .collect { state ->
                    // Photos applied (gone from the session) leave the selection too.
                    if (mutableSelection.value.isNotEmpty()) {
                        val present = state.sections.flatMapTo(HashSet()) { s -> s.items.map { it.item.id } }
                        mutableSelection.update { it intersect present }
                    }
                    mutableState.value = ReviewScreenState.Ready(state)
                }
        }
    }

    /** Orders the section with [key] by [choice] (null: the session's order); the other sections keep theirs. */
    fun sortSection(key: String, choice: SortChoice?) {
        sorts.value = if (choice == null) sorts.value - key else sorts.value + (key to choice)
    }

    /** Adds the photo [id] to the selection, or takes it out. */
    fun toggleSelected(id: Long) = mutableSelection.update { if (id in it) it - id else it + id }

    /** Adds all of [ids] to the selection (a whole group) or takes them all out. */
    fun setSelected(ids: Collection<Long>, selected: Boolean) =
        mutableSelection.update { if (selected) it + ids else it - ids.toSet() }

    fun clearSelection() {
        mutableSelection.value = emptySet()
    }

    /** Gives every selected photo [decision] ([folderId] for a move) in one change, then ends the selection. */
    fun changeSelected(decision: Decision, folderId: Long? = null) {
        val ids = mutableSelection.value
        if (ids.isEmpty()) return
        live?.edit { setDecisions(ids, decision, folderId) }
        clearSelection()
    }

    /** Changes one item's decision; [folderId] is needed for [Decision.MOVE]. */
    fun change(index: Int, decision: Decision, folderId: Long? = null) {
        live?.edit { setDecision(index, decision, folderId) }
    }

    /**
     * Starts the session again: every decision cleared, swiping back at the first photo, nothing selected. Not while
     * applying (or before the session is open): then returns false and changes nothing.
     */
    fun restart(): Boolean {
        val session = live
        if (session == null || applying?.isActive == true) return false
        session.restart()
        clearSelection()
        return true
    }

    /**
     * Deletes and moves the files the user confirmed, one by one. Applied items leave the session (store and
     * memory) in batches; failures keep their decision for a retry. Safe to interrupt: what was applied is recorded
     * (a repeat finds deleted files gone and moved files in place).
     */
    fun startApply() {
        val session = live ?: return
        if (applying?.isActive == true) return
        // From the sections, not the session's folders: a move into a folder of another session is applied too.
        val folders = (state.value as? ReviewScreenState.Ready)?.state?.sections.orEmpty()
            .mapNotNull { it.folder }.associate { it.id to it.path }
        val engine = session.engine
        val work = (0 until engine.size).map(engine::itemAt)
            .filter { it.decision == Decision.DELETE || it.decision == Decision.MOVE }
        applying = viewModelScope.launch {
            val applied = mutableListOf<Long>()
            val failures = mutableListOf<ApplyFailure>()
            val touched = mutableListOf<String>()
            var committed = 0
            suspend fun commit() {
                val batch = applied.subList(committed, applied.size).toList()
                // Refused on a full phone: they stay in the session until a later try, when deletes have made room.
                if (batch.isEmpty() || !written { store.removeItems(batch) }) return
                session.edit { remove(batch.toSet()) }
                committed = applied.size
            }
            var finished = false
            mutableApply.value = ApplyState.Running(0, work.size)
            try {
                work.forEachIndexed { index, item ->
                    when (val result = applyOne(item, folders)) {
                        is FileResult.Done -> {
                            applied += item.id
                            touched += item.path
                            result.newPath?.let(touched::add)
                        }
                        is FileResult.Failed -> failures += ApplyFailure(item, result.reason)
                    }
                    if (applied.size - committed >= COMMIT_BATCH) commit()
                    mutableApply.value = ApplyState.Running(index + 1, work.size)
                }
                finished = true
            } finally {
                withContext(NonCancellable) {
                    files.announce(touched)
                    commit()
                    val notSaved = committed < applied.size
                    mutableApply.value = ApplyState.Finished(applied.size, failures, stopped = !finished, notSaved)
                }
            }
        }
    }

    /** Stops after the file being worked on. */
    fun cancelApply() {
        applying?.cancel()
    }

    /** Back to the review after reading the result. */
    fun dismissApplyResult() {
        if (mutableApply.value is ApplyState.Finished) mutableApply.value = ApplyState.Idle
    }

    /** Only the photo the user saw: a session can be weeks old, and another file can have its name by now. */
    private suspend fun applyOne(item: SessionItem, folders: Map<Long, String>): FileResult = when {
        files.isChanged(item.path, item.sizeBytes, item.dateModified) -> FileResult.Failed(FailureReason.CHANGED)
        item.decision == Decision.DELETE -> files.delete(item.path)
        else -> folders[item.targetFolderId]?.let { files.move(item.path, it) }
            ?: FileResult.Failed(FailureReason.UNKNOWN_FOLDER)
    }

    override fun onCleared() {
        live?.let(sessions::release)
    }
}

/**
 * One pass over the session: O(items), plus O(n log n) for each section with its own order ([sorts], by key). [own]:
 * the session's folders, in tray order; [all]: every folder known, for the names of moves set into any other.
 */
internal fun group(
    session: LiveSession,
    own: List<TargetFolder>,
    all: List<TargetFolder>,
    sorts: Map<String, SortChoice> = emptyMap(),
): ReviewState {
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
    val folders = (own + all).distinctBy { it.id }
    val known = folders.associateBy { it.id }
    fun section(decision: Decision, items: List<ReviewItem>, folder: TargetFolder? = null): ReviewSection {
        val plain = ReviewSection(decision, items, items.sumOf { it.item.sizeBytes }, folder)
        val sort = sorts[plain.key()] ?: return plain
        return plain.copy(items = items.sortedFor(sort), sort = sort)
    }
    val sections = buildList {
        add(section(Decision.DELETE, byDecision.getValue(Decision.DELETE)))
        // Moves in tray order, then into folders of other sessions; a folder that no longer exists comes last.
        folders.forEach { folder -> byFolder[folder.id]?.let { add(section(Decision.MOVE, it, folder)) } }
        byFolder.filterKeys { it !in known }.values.forEach { add(section(Decision.MOVE, it)) }
        add(section(Decision.KEEP, byDecision.getValue(Decision.KEEP)))
        add(section(Decision.UNDECIDED, byDecision.getValue(Decision.UNDECIDED)))
    }.filter { it.items.isNotEmpty() }
    val totals = engine.totals
    return ReviewState(
        name = session.info.setup.name,
        sections = sections,
        folders = own,
        deleteCount = totals.count(Decision.DELETE),
        moveCount = totals.count(Decision.MOVE),
        freedBytes = totals.bytes(Decision.DELETE),
    )
}

/** [items] in [choice]'s order (never random: the review does not offer it). */
private fun List<ReviewItem>.sortedFor(choice: SortChoice): List<ReviewItem> {
    val byId = associateBy { it.item.id }
    return map { it.item }.sortedFor(choice.order, seed = 0).map { byId.getValue(it.id) }
}

private const val UNKNOWN_FOLDER = -1L

/** Applied items are removed from the session in groups this size (and at the end). */
private const val COMMIT_BATCH = 50
