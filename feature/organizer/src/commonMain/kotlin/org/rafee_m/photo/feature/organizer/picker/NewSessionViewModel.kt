package org.rafee_m.photo.feature.organizer.picker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.FolderStore
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.SessionStore
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.data.written
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.UniversalPlacement
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.folders.FolderBrowser
import kotlin.random.Random

/** The two steps of starting a session: what to sort, then the folders to sort it into. */
enum class PickerStep { SOURCES, FOLDERS }

/** Why a session could not be started. */
enum class PickerFailure {
    /** The photos in the selection could not be listed. */
    NOT_READ,

    /** The session could not be written (a full phone). */
    NOT_SAVED,
}

/** What was picked, for a tool that takes sources only (the deduplicator): a name for its session, paths, media. */
data class PickedSources(val name: String, val sources: List<String>, val mediaTypes: Set<MediaType>)

/** Everything the new-session screen shows. */
data class NewSessionState(
    val step: PickerStep = PickerStep.SOURCES,
    val roots: List<StorageRoot> = emptyList(),
    /** The open root, or null while the list of roots is shown. */
    val root: StorageRoot? = null,
    /** The open folder, or null while the list of roots is shown. */
    val folder: String? = null,
    val entries: List<FolderEntry> = emptyList(),
    val loading: Boolean = false,
    /** Chosen folders and files, in the order they were ticked. */
    val selected: List<FolderEntry> = emptyList(),
    val mediaTypes: Set<MediaType> = MediaType.entries.toSet(),
    /** The order of the list of the open folder (not of the session). */
    val sort: PickerSort = PickerSort.DEFAULT,
    val creating: Boolean = false,
    val foundNothing: Boolean = false,
    val failure: PickerFailure? = null,
    /** The folder step: universal folders (unsaved changes included) and the folders picked for this session. */
    val folderStep: FolderStepState = FolderStepState(),
) {
    /** Path segments from the root to the open folder, for the breadcrumb. */
    val trail: List<String>
        get() = folder?.removePrefix(root?.path.orEmpty())?.split('/')?.filter { it.isNotEmpty() }.orEmpty()

    fun isSelected(path: String) = selected.any { it.path == path }

    /** Ticked itself, or inside a ticked folder (then it is included already and cannot be ticked alone). */
    fun isIncluded(path: String) = selected.any { it.path == path || (it.isFolder && path.startsWith(it.path + "/")) }

    /** Something to sort is chosen: the first step can go on to the folders. */
    val canContinue: Boolean get() = canContinue(PickerPurpose.SORT)

    /** The main button can be used: something ticked (unless [purpose] needs nothing), a media type, not busy. */
    fun canContinue(purpose: PickerPurpose): Boolean =
        (selected.isNotEmpty() || !purpose.needsSelection) && mediaTypes.isNotEmpty() && !creating
}

/**
 * Browses storage and builds a new session from what the user picks: the sources ([next] scans them), then the
 * session's target folders ([start]): the ticked ones, universal ones at [universalPlacement]. Folders picked here
 * reach the folder library only when the session starts; universal changes are stored only by [saveUniversal].
 */
@Suppress("TooManyFunctions") // One function per user action on the screen.
class NewSessionViewModel(
    private val library: MediaLibrary,
    private val store: SessionStore,
    private val folders: FolderStore,
    private val universalPlacement: UniversalPlacement,
    /** The order the session starts in (Settings); the swipe screen can change it later. */
    private val sessionSort: SortChoice = SortChoice.NEWEST,
) : ViewModel() {
    private val mutableState = MutableStateFlow(NewSessionState())
    val state: StateFlow<NewSessionState> = mutableState.asStateFlow()
    private var listing: Job? = null

    /** Browsing for the folder step's folder picker. */
    val folderBrowser = FolderBrowser(library, viewModelScope)

    /** The scan behind the folder step: what the session will hold. Kept out of the state (it can be large). */
    private var scanned: Pair<SessionSetup, List<SessionItem>>? = null
    private var scanning: Job? = null

    init {
        viewModelScope.launch {
            folders.universal.collect { stored ->
                updateStep { withStoredUniversal(stored.map { it.path }) }
            }
        }
    }

    /** Call when storage access becomes available (and again after it was granted). */
    fun refresh() {
        mutableState.update { it.copy(roots = library.roots()) }
        state.value.folder?.let { load(it) }
    }

    fun openRoot(root: StorageRoot) {
        mutableState.update { it.copy(root = root) }
        load(root.path)
    }

    fun open(entry: FolderEntry) {
        if (entry.isFolder) load(entry.path) else toggle(entry)
    }

    /** Opens the [index]-th folder of the breadcrumb; -1 is the root itself. */
    fun openTrail(index: Int) {
        val current = state.value
        val root = current.root ?: return
        val path = (listOf(root.path.trimEnd('/')) + current.trail.take(index + 1)).joinToString("/")
        load(path)
    }

    /**
     * From the folder step back to the sources; stops a scan; otherwise up one folder. Returns false when already at
     * the list of roots (the screen should close).
     */
    fun up(): Boolean {
        val current = state.value
        val folder = current.folder
        when {
            stopScan() -> Unit
            current.creating -> Unit // the session is being saved: it opens next; going back now would only flash
            current.step == PickerStep.FOLDERS -> {
                scanned = null
                mutableState.update { it.copy(step = PickerStep.SOURCES, failure = null) }
            }
            folder == null -> return false
            folder == current.root?.path -> {
                listing?.cancel()
                mutableState.update { it.copy(root = null, folder = null, entries = emptyList(), loading = false) }
            }
            else -> load(folder.substringBeforeLast('/'))
        }
        return true
    }

    /** A choice made during a scan stops it: it would go on with the old one. */
    fun toggle(entry: FolderEntry) = choose { state ->
        val selected = if (state.isSelected(entry.path)) {
            state.selected.filterNot { it.path == entry.path }
        } else {
            // A newly ticked folder includes everything ticked inside it.
            state.selected.filterNot { entry.isFolder && it.path.startsWith(entry.path + "/") } + entry
        }
        state.copy(selected = selected, foundNothing = false, failure = null)
    }

    /** Ticks or unticks the open folder itself. */
    fun toggleCurrentFolder() {
        val folder = state.value.folder ?: return
        toggle(FolderEntry(folder, folder.substringAfterLast('/'), type = null))
    }

    fun setMediaType(type: MediaType, included: Boolean) = choose {
        val types = if (included) it.mediaTypes + type else it.mediaTypes - type
        it.copy(mediaTypes = types, foundNothing = false, failure = null)
    }

    private fun choose(change: (NewSessionState) -> NewSessionState) {
        stopScan()
        mutableState.update(change)
    }

    /** False when no scan is running. */
    private fun stopScan(): Boolean {
        val running = scanning?.takeIf { it.isActive } ?: return false
        running.cancel()
        mutableState.update { it.copy(creating = false) }
        return true
    }

    /** Sorts the open folder's list now (on the main thread, once per change) and every folder opened after. */
    fun setSort(sort: PickerSort) = mutableState.update { it.copy(sort = sort, entries = sort.sorted(it.entries)) }

    /** Scans the selection; then the folder step, or "found nothing" when there is no media in it. */
    fun next() {
        val current = state.value
        if (!current.canContinue) return
        mutableState.update { it.copy(creating = true, foundNothing = false, failure = null) }
        scanning = viewModelScope.launch {
            val setup = SessionSetup(
                name = sessionName(current.selected),
                sources = current.selected.map { it.path },
                mediaTypes = current.mediaTypes,
                sort = sessionSort.order,
                seed = Random.nextLong(),
            )
            val items = try {
                library.scan(setup)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
                // The media index refused (no access) or failed.
                mutableState.update { it.copy(creating = false, failure = PickerFailure.NOT_READ) }
                return@launch
            }
            scanned = if (items.isEmpty()) null else setup to items
            mutableState.update {
                it.copy(
                    creating = false,
                    foundNothing = items.isEmpty(),
                    step = if (items.isEmpty()) PickerStep.SOURCES else PickerStep.FOLDERS,
                )
            }
        }
    }

    private fun updateStep(change: FolderStepState.() -> FolderStepState) =
        mutableState.update { it.copy(folderStep = it.folderStep.change()) }

    /** Folders from the folder picker join the selected ones, ticked. */
    fun addFolders(paths: List<String>) = updateStep { add(paths) }

    fun toggleFolder(path: String) = updateStep { toggle(path) }

    fun removeFolder(path: String) = updateStep { remove(path) }

    fun tickAllFolders(universal: Boolean, ticked: Boolean) = updateStep { tickAll(universal, ticked) }

    fun starFolder(path: String) = updateStep { star(path) }

    fun unstarFolder(path: String) = updateStep { unstar(path) }

    fun reorderUniversal(paths: List<String>) = updateStep { reorderUniversal(paths) }

    fun reorderSelected(paths: List<String>) = updateStep { reorderSelected(paths) }

    fun sortFolders(sort: FolderSort) = updateStep { sort(sort) }

    /** Saves are written one after another, in the order made. */
    private val saving = Mutex()

    /**
     * Stores the universal folders as shown (Settings uses the same list), in one transaction. Not cancelled by
     * leaving the screen.
     */
    fun saveUniversal() {
        val paths = state.value.folderStep.universal.map { it.path }
        updateStep { saved() }
        viewModelScope.launch {
            withContext(NonCancellable) { saving.withLock { written { folders.setUniversalPaths(paths) } } }
        }
    }

    /**
     * Saves the scanned session with exactly the ticked folders (universal ones at their place; none when nothing is
     * ticked: "Skip"), and reports its id.
     */
    fun start(onCreated: (Long) -> Unit) {
        val (setup, items) = scanned ?: return
        if (state.value.creating) return
        val paths = state.value.folderStep.sessionPaths(universalPlacement)
        mutableState.update { it.copy(creating = true, failure = null) }
        viewModelScope.launch {
            var created: Long? = null
            written {
                val id = store.create(setup, items)
                created = id
                folders.setSessionFolders(id, paths.map { folders.add(it).id }.distinct())
            }
            // A session that only lost its folders opens all the same: they can be added while swiping.
            val failure = if (created == null) PickerFailure.NOT_SAVED else null
            mutableState.update { it.copy(creating = false, failure = failure) }
            created?.let(onCreated)
        }
    }

    private fun load(folder: String) {
        listing?.cancel()
        // Another folder: drop the old rows at once, so nothing is shown (or tapped) under the wrong folder.
        mutableState.update {
            it.copy(folder = folder, loading = true, entries = if (folder == it.folder) it.entries else emptyList())
        }
        listing = viewModelScope.launch {
            val listed = library.list(folder)
            // The library lists in the default order, sorted on its own thread; any other order is sorted here.
            mutableState.update {
                val entries = if (it.sort == PickerSort.DEFAULT) listed else it.sort.sorted(listed)
                it.copy(entries = entries, loading = false)
            }
        }
    }

    /**
     * What was picked for a tool that takes sources only: a name, the paths, the media types; nothing ticked is
     * allowed where [purpose] says so (no name, no paths: the tool adds its own). Null when not ready (no media type).
     */
    fun pickedSources(purpose: PickerPurpose): PickedSources? {
        val current = state.value
        return if (current.canContinue(purpose)) {
            val name = if (current.selected.isEmpty()) "" else sessionName(current.selected)
            PickedSources(name, current.selected.map { it.path }, current.mediaTypes)
        } else {
            null
        }
    }

    private fun sessionName(selected: List<FolderEntry>): String {
        val first = selected.first().name
        return if (selected.size == 1) first else "$first +${selected.size - 1}"
    }
}
