package org.rafee_m.photo.feature.dedup.results

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.data.DedupScope
import org.rafee_m.photo.core.data.DedupSessionInfo
import org.rafee_m.photo.core.data.ScanResult
import org.rafee_m.photo.core.data.written
import org.rafee_m.photo.core.dedup.DismissedPair
import org.rafee_m.photo.core.dedup.DuplicateSet
import org.rafee_m.photo.core.dedup.Grouping
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.dedup.Proposal
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.dedup.SetMarks
import org.rafee_m.photo.core.dedup.SimilarityLevel
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.DedupDependencies

/**
 * One deduplicator session's results. Scans when opened (fast where results are saved), when asked, and when an
 * option that changes what is searched changes; every other choice (level, keeper rules, orders, marks) regroups the
 * last scan without reading a file. The scan runs only while this screen is open (`project.md` §5.6 rule 1).
 */
@Suppress("TooManyFunctions") // One function per user action on the screen.
class ResultsViewModel(
    private val deps: DedupDependencies,
    private val sessionId: Long,
    config: Flow<DedupConfig>,
) : ViewModel() {
    private val mutableState = MutableStateFlow<ResultsState>(ResultsState.Loading)
    val state: StateFlow<ResultsState> = mutableState.asStateFlow()

    private val mutableName = MutableStateFlow("")

    /** The session's name, shown from the first frame of the scan. */
    val name: StateFlow<String> = mutableName.asStateFlow()

    private var session: DedupSessionInfo? = null
    private var options: DedupConfig? = null
    private var scan: ScanResult? = null
    private var scanning: Job? = null
    private var grouping: Job? = null

    /** The user's choices: path → keep. */
    private var chosen: Map<String, Boolean> = emptyMap()
    private var dismissed: Set<DismissedPair> = emptySet()
    private var level: SimilarityLevel? = null
    private var filter: SetKind? = null

    /** Sets as last grouped (before the filter and the order). */
    private var sets: List<DuplicateSet> = emptyList()

    /** [sets] as shown, reused while unchanged: a tap rebuilds only the set it changed. Main thread only. */
    private var shown = SetUiCache()

    /** Files deleted while this screen was open: gone from every set at once. */
    private val removed = HashSet<String>()

    private val mutableDelete = MutableStateFlow<DeleteState>(DeleteState.Idle)

    /** Deleting the marked photos: the question, the wait with Undo, progress, the outcome. */
    val delete: StateFlow<DeleteState> = mutableDelete.asStateFlow()
    private var deleting: Job? = null

    /**
     * Choices are written one after another, in the order made (a fair lock), not in a race for the database: each
     * write switches to the database's threads, so two quick taps (mark, then unmark) could otherwise be stored in
     * the opposite order and the screen would come back with the earlier one. The lock is queued for on the main
     * thread, before the first suspension, so the queue keeps the order of the calls. Writes are not cancelled by
     * leaving the screen.
     *
     * Declared before `init`: Kotlin sets properties in the order written, and the work `init` starts can reach
     * [write] before the constructor ends (on the main thread, nothing in it has to wait when the database and the
     * grouping answer at once), so a lock declared later would still be null then.
     */
    private val writing = Mutex()

    init {
        viewModelScope.launch {
            val found = deps.store.session(sessionId)
            if (found == null) {
                mutableState.value = ResultsState.Missing
                return@launch
            }
            session = found
            mutableName.value = found.name
            chosen = deps.store.marks(sessionId)
            dismissed = deps.store.dismissed()
            config.collect { next ->
                val previous = options
                options = next
                if (level == null) level = next.level
                if (previous == null || previous.searchChanged(next)) rescan() else regroup()
            }
        }
    }

    /** Scans again (after Stop, or to pick up new photos). */
    fun rescan() {
        val current = session ?: return
        val config = options ?: return
        undoDelete() // the waiting banner leaves with the results it belongs to
        paused = false
        scanning?.cancel()
        grouping?.cancel()
        // The last scan's results are not shown again (by a regroup or a choice) while this one runs or after it stops.
        scan = null
        sets = emptyList()
        scanning = viewModelScope.launch {
            val me = coroutineContext[Job]
            val scope = DedupScope(current.sources, current.mediaTypes, config.includeHidden, config.minSizeBytes)
            try {
                val result = deps.scanner.scan(scope, config.analysis) { progress ->
                    mutableState.value = ResultsState.Scanning(progress)
                }
                scan = result
                removed.clear() // a fresh listing: files deleted before it are simply not in it
                regroupNow()
            } catch (cancelled: CancellationException) {
                // Only this scan's own stop shows "stopped": a scan replaced by a new one says nothing.
                if (scanning === me) mutableState.value = ResultsState.Stopped
                throw cancelled
            } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
                // A listing refused (no storage access) or storage removed: say so, keep the screen.
                mutableState.value = ResultsState.Failed
            }
        }
    }

    /** Stops the scan between files; what was read is saved. */
    fun stop() {
        scanning?.cancel()
    }

    /** A scan stopped because the screen left the foreground; [resume] continues it. */
    private var paused = false

    /**
     * The screen left the foreground (another app, or a screen over this one): work happens only while it is shown
     * (`project.md` §5.6). A running scan stops (what was read is saved) and a delete still waiting for Undo is
     * cancelled, so nothing is deleted unseen. A delete already running goes on: the user saw it start.
     */
    fun pause() {
        if (scanning?.isActive == true) {
            paused = true
            scanning?.cancel()
        }
        undoDelete()
    }

    /** The screen is shown again: a scan stopped by [pause] continues (from the saved results). */
    fun resume() {
        if (!paused) return
        paused = false
        rescan()
    }

    fun setLevel(next: SimilarityLevel) {
        if (next == level) return
        level = next
        regroup()
    }

    fun setFilter(kind: SetKind?) {
        filter = kind
        publish()
    }

    /** Keep ([keep] true) or delete [path]; refused when it is the last kept member of its set. */
    fun setKeep(path: String, keep: Boolean) {
        val set = sets.firstOrNull { s -> s.members.any { it.file.path == path } } ?: return
        if (!keep && !marks(set).canDelete(path)) return
        choose(mapOf(path to keep))
    }

    /** Accepts every open suggestion of the set with [key]. */
    fun acceptSuggestions(key: String) {
        val set = sets.firstOrNull { it.key == key } ?: return
        choose(openSuggestions(set).associateWith { false })
    }

    /** Accepts every open suggestion of every set shown (the kind filter applies). */
    fun acceptAllSuggestions() {
        val shown = sets.filter { filter == null || it.kind == filter }
        choose(shown.flatMap { openSuggestions(it) }.associateWith { false })
    }

    /** Puts every marked suggestion of every set shown back to an open one (the kind filter applies). */
    fun unmarkAllSuggestions() {
        val shown = sets.filter { filter == null || it.kind == filter }
        clear(shown.flatMap { markedSuggestions(it) })
    }

    /** "Not duplicates": the set's photos are never grouped together again, in any session. */
    fun dismiss(key: String) {
        val set = sets.firstOrNull { it.key == key } ?: return
        val hashed = set.members.mapNotNull { m -> set.hashes[m.file.path]?.let { m.file.sizeBytes to it } }.distinct()
        val pairs = hashed.indices.flatMap { i ->
            (i + 1 until hashed.size).map { j ->
                DismissedPair.of(hashed[i].first, hashed[i].second, hashed[j].first, hashed[j].second)
            }
        }
        if (pairs.isEmpty()) return
        dismissed = dismissed + pairs
        write { deps.store.dismiss(pairs) }
        regroup()
    }

    /** Asks before deleting every photo marked now, in every set (what the bar counts). */
    fun askDelete() {
        if (mutableDelete.value != DeleteState.Idle) return
        val marked = sets.flatMap { set -> marks(set).deletedFiles.map { set.kind to it } }
        if (marked.isEmpty()) return
        mutableDelete.value = DeleteState.Confirm(
            DeletePlan(
                paths = marked.map { it.second.path }.toSet(),
                perKind = marked.groupingBy { it.first }.eachCount(),
                bytes = marked.sumOf { it.second.sizeBytes },
            ),
        )
    }

    fun cancelDelete() {
        if (mutableDelete.value is DeleteState.Confirm) mutableDelete.value = DeleteState.Idle
    }

    /** Confirmed: waits [UNDO_SECONDS] (Undo cancels, so does leaving the screen), then deletes. */
    fun confirmDelete() {
        val plan = (mutableDelete.value as? DeleteState.Confirm)?.plan ?: return
        deleting = viewModelScope.launch {
            try {
                for (left in UNDO_SECONDS downTo 1) {
                    mutableDelete.value = DeleteState.Waiting(plan.count, left)
                    delay(SECOND_MILLIS)
                }
            } catch (cancelled: CancellationException) {
                mutableDelete.value = DeleteState.Idle
                throw cancelled
            }
            deleteNow(plan.paths)
        }
    }

    /** Cancels a confirmed delete while it waits; nothing was touched. */
    fun undoDelete() {
        if (mutableDelete.value !is DeleteState.Waiting) return
        deleting?.cancel()
        mutableDelete.value = DeleteState.Idle
    }

    /** Stops after the photo being deleted. */
    fun stopDelete() {
        if (mutableDelete.value is DeleteState.Running) deleting?.cancel()
    }

    /** Tries the photos the system refused again (already confirmed: no wait). */
    fun retryDelete() {
        val finished = mutableDelete.value as? DeleteState.Finished ?: return
        val refused = finished.notDeleted.filter { it.reason == NotDeletedReason.REFUSED }.map { it.path }.toSet()
        if (refused.isEmpty()) return
        deleting = viewModelScope.launch { deleteNow(refused, earlier = finished) }
    }

    fun closeDeleteResult() {
        if (mutableDelete.value is DeleteState.Finished) mutableDelete.value = DeleteState.Idle
    }

    /**
     * Deletes the [confirmed] photos that are still marked (one kept during the wait stays; one marked during it was
     * not confirmed), each checked just before against its set's kept photos.
     */
    private suspend fun deleteNow(confirmed: Set<String>, earlier: DeleteState.Finished? = null) {
        val victims = sets.flatMap { set ->
            val marks = marks(set)
            marks.deletedFiles.filter { it.path in confirmed }.map { Victim(it, marks.keptFiles) }
        }
        val gone = mutableListOf<MediaFile>()
        val notDeleted = mutableListOf<NotDeleted>()
        var finished = false
        mutableDelete.value = DeleteState.Running(0, victims.size)
        try {
            victims.forEachIndexed { index, victim ->
                currentCoroutineContext().ensureActive() // Stop acts between photos
                // A delete that has started is seen through and recorded, whatever happens meanwhile.
                val reason = withContext(NonCancellable) { deps.deleteChecked(victim) }
                if (reason == null) gone += victim.file else notDeleted += NotDeleted(victim.file.path, reason)
                mutableDelete.value = DeleteState.Running(index + 1, victims.size)
            }
            finished = true
        } finally {
            withContext(NonCancellable) {
                val paths = gone.map { it.path }
                if (paths.isNotEmpty()) {
                    written { deps.store.forget(paths) }
                    deps.fileOperations.announce(paths)
                    removedFiles(paths)
                }
                // A retry adds to the earlier outcome: what was deleted then, and what stayed for other reasons.
                val kept = earlier?.notDeleted.orEmpty().filter { it.reason != NotDeletedReason.REFUSED }
                mutableDelete.value = DeleteState.Finished(
                    deleted = (earlier?.deleted ?: 0) + gone.size,
                    freedBytes = (earlier?.freedBytes ?: 0) + gone.sumOf { it.sizeBytes },
                    notDeleted = kept + notDeleted,
                    stopped = !finished,
                )
            }
        }
    }

    private fun openSuggestions(set: DuplicateSet): List<String> {
        val marks = marks(set)
        return set.members.map { it.file.path }.filter { marks.isOpenSuggestion(it, chosen) }
    }

    /** Members only suggested for deletion that the user marked. */
    private fun markedSuggestions(set: DuplicateSet): List<String> {
        val marks = marks(set)
        return set.members.map { it.file.path }
            .filter { marks.proposals[it] == Proposal.SUGGEST_DELETE && marks.isDeleted(it) }
    }

    /** Forgets the user's choices for [paths]: each goes back to what was proposed. */
    private fun clear(paths: List<String>) {
        if (paths.isEmpty()) return
        chosen = chosen - paths.toSet()
        shown.forget(paths)
        write { deps.store.setMarks(sessionId, paths.associateWith { null }) }
        publish()
    }

    private fun choose(changes: Map<String, Boolean>) {
        if (changes.isEmpty()) return
        chosen = chosen + changes
        shown.forget(changes.keys)
        write { deps.store.setMarks(sessionId, changes) }
        publish()
    }

    private fun regroup() {
        if (scan == null) return
        grouping?.cancel()
        grouping = viewModelScope.launch { regroupNow() }
    }

    private suspend fun regroupNow() {
        val analysis = scan?.analysis ?: return
        val config = options ?: return
        val before = chosen
        val deleted = removed.toSet() // copied here: the main thread may add to it meanwhile
        // Grouping and building every set as shown are the heavy part: both off the main thread.
        val (grouped, built) = withContext(Dispatchers.Default) {
            val grouped = Grouping.group(analysis, config.grouping(level ?: config.level, dismissed, deleted))
            grouped to SetUiCache().apply { grouped.forEach { get(it, before, config) } }
        }
        sets = grouped
        shown = built
        // Choices made meanwhile: their sets are built again.
        if (chosen !== before) shown.forget((chosen.keys + before.keys).filter { chosen[it] != before[it] })
        publish()
        saveSummary()
    }

    private fun publish() {
        val config = options ?: return
        val result = scan ?: return
        // The filter's last set is gone (deleted, not duplicates, a regroup): show every kind, not an empty list.
        if (filter != null && sets.none { it.kind == filter }) filter = null
        mutableState.value = ResultsState.Ready(
            present(
                name = session?.name.orEmpty(),
                result = result,
                sets = sets,
                chosen = chosen,
                config = config,
                level = level ?: config.level,
                filter = filter,
                cache = shown,
            ),
        )
    }

    /** The session list shows how many sets and how much they could free. */
    private fun saveSummary() {
        val possible = sets.sumOf { set -> set.members.drop(1).sumOf { it.file.sizeBytes } }
        write { deps.store.saveSummary(sessionId, sets.size, possible) }
    }

    private fun marks(set: DuplicateSet) = SetMarks(set, chosen, (options ?: DedupConfig()).markDefaults)

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { withContext(NonCancellable) { writing.withLock { written(block) } } }
    }

    /** Returns once the results no longer show them, so the outcome never stands over photos already gone. */
    private suspend fun removedFiles(paths: Collection<String>) {
        removed += paths
        chosen = chosen - paths.toSet()
        grouping?.cancel()
        regroupNow()
    }

    private companion object {
        const val UNDO_SECONDS = 5
        const val SECOND_MILLIS = 1_000L
    }
}

/** Options that change what a scan reads or finds (anything else only regroups). */
private fun DedupConfig.searchChanged(next: DedupConfig): Boolean =
    analysis != next.analysis || includeHidden != next.includeHidden || minSizeBytes != next.minSizeBytes
