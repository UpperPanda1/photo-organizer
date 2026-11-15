package org.rafee_m.photo.feature.organizer.picker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.SessionStore
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.feature.organizer.SortChoice
import kotlin.random.Random

/** Everything the new-session screen shows. */
data class NewSessionState(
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
    val sort: SortChoice = SortChoice.NEWEST,
    val creating: Boolean = false,
    val foundNothing: Boolean = false,
) {
    /** Path segments from the root to the open folder, for the breadcrumb. */
    val trail: List<String>
        get() = folder?.removePrefix(root?.path.orEmpty())?.split('/')?.filter { it.isNotEmpty() }.orEmpty()

    fun isSelected(path: String) = selected.any { it.path == path }

    /** Ticked itself, or inside a ticked folder (then it is included already and cannot be ticked alone). */
    fun isIncluded(path: String) = selected.any { it.path == path || (it.isFolder && path.startsWith(it.path + "/")) }

    val canStart: Boolean get() = selected.isNotEmpty() && mediaTypes.isNotEmpty() && !creating
}

/** Browses storage and builds a new session from what the user picks. */
@Suppress("TooManyFunctions") // One function per user action on the screen.
class NewSessionViewModel(private val library: MediaLibrary, private val store: SessionStore) : ViewModel() {
    private val mutableState = MutableStateFlow(NewSessionState())
    val state: StateFlow<NewSessionState> = mutableState.asStateFlow()
    private var listing: Job? = null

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

    /** Goes up one folder; returns false when already at the list of roots (the screen should close). */
    fun up(): Boolean {
        val current = state.value
        val folder = current.folder ?: return false
        if (folder == current.root?.path) {
            listing?.cancel()
            mutableState.update { it.copy(root = null, folder = null, entries = emptyList(), loading = false) }
        } else {
            load(folder.substringBeforeLast('/'))
        }
        return true
    }

    fun toggle(entry: FolderEntry) = mutableState.update { state ->
        val selected = if (state.isSelected(entry.path)) {
            state.selected.filterNot { it.path == entry.path }
        } else {
            // A newly ticked folder includes everything ticked inside it.
            state.selected.filterNot { entry.isFolder && it.path.startsWith(entry.path + "/") } + entry
        }
        state.copy(selected = selected, foundNothing = false)
    }

    /** Ticks or unticks the open folder itself. */
    fun toggleCurrentFolder() {
        val folder = state.value.folder ?: return
        toggle(FolderEntry(folder, folder.substringAfterLast('/'), type = null))
    }

    fun setMediaType(type: MediaType, included: Boolean) = mutableState.update {
        it.copy(mediaTypes = if (included) it.mediaTypes + type else it.mediaTypes - type, foundNothing = false)
    }

    fun setSort(choice: SortChoice) = mutableState.update { it.copy(sort = choice) }

    /** Scans the selection, saves the new session and reports its id; reports nothing if no media was found. */
    fun start(onCreated: (Long) -> Unit) {
        val current = state.value
        if (!current.canStart) return
        mutableState.update { it.copy(creating = true, foundNothing = false) }
        viewModelScope.launch {
            val setup = SessionSetup(
                name = sessionName(current.selected),
                sources = current.selected.map { it.path },
                mediaTypes = current.mediaTypes,
                sort = current.sort.order,
                seed = Random.nextLong(),
            )
            val items = library.scan(setup)
            if (items.isEmpty()) {
                mutableState.update { it.copy(creating = false, foundNothing = true) }
                return@launch
            }
            val id = store.create(setup, items)
            mutableState.update { it.copy(creating = false) }
            onCreated(id)
        }
    }

    private fun load(folder: String) {
        listing?.cancel()
        // Another folder: drop the old rows at once, so nothing is shown (or tapped) under the wrong folder.
        mutableState.update {
            it.copy(folder = folder, loading = true, entries = if (folder == it.folder) it.entries else emptyList())
        }
        listing = viewModelScope.launch {
            val entries = library.list(folder)
            mutableState.update { it.copy(entries = entries, loading = false) }
        }
    }

    private fun sessionName(selected: List<FolderEntry>): String {
        val first = selected.first().name
        return if (selected.size == 1) first else "$first +${selected.size - 1}"
    }
}
