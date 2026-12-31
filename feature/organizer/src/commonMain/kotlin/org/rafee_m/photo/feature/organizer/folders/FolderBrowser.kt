package org.rafee_m.photo.feature.organizer.folders

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.StorageRoot

/** What the folder picker shows: storage roots, or the sub-folders of [folder]; and the folders ticked so far. */
data class FolderBrowserState(
    val roots: List<StorageRoot> = emptyList(),
    val folder: String? = null,
    val subfolders: List<String> = emptyList(),
    val loading: Boolean = false,
    /** Ticked folders (existing, or new ones named here), in the order they were ticked. */
    val selected: List<String> = emptyList(),
    /**
     * The picker is shown. Kept here (in the screen's view model), so it survives rotation; after the process was
     * killed the view model is new and the picker closed, never a blank one over a screen in another state.
     */
    val open: Boolean = false,
) {
    /** The storage root the open folder is on. */
    val root: StorageRoot?
        get() = folder?.let { open ->
            roots.firstOrNull { open == it.path || open.startsWith(it.path.trimEnd('/') + "/") }
        }

    /** Path segments from the root to the open folder, for the breadcrumb. */
    val trail: List<String>
        get() = folder?.removePrefix(root?.path.orEmpty())?.split('/')?.filter { it.isNotEmpty() }.orEmpty()
}

/**
 * Folder-only browsing for choosing target folders: several can be ticked, in any folders, before they are added
 * together. Reads one directory per step.
 */
class FolderBrowser(private val library: MediaLibrary, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(FolderBrowserState())
    val state: StateFlow<FolderBrowserState> = mutableState.asStateFlow()
    private var listing: Job? = null

    /** Opens the picker at the storage roots with nothing ticked. */
    fun start() {
        listing?.cancel()
        mutableState.value = FolderBrowserState(roots = library.roots(), open = true)
    }

    /** Closes the picker (added, cancelled or backed out of). */
    fun close() {
        listing?.cancel()
        mutableState.update { it.copy(open = false) }
    }

    fun open(path: String) {
        listing?.cancel()
        // Another folder: drop the old rows at once, so nothing is shown (or tapped) under the wrong folder.
        mutableState.update { it.copy(folder = path, subfolders = emptyList(), loading = true) }
        listing = scope.launch {
            val folders = library.list(path).filter { it.isFolder }.map { it.path }
            mutableState.update { it.copy(subfolders = folders, loading = false) }
        }
    }

    /** Opens the [index]-th folder of the breadcrumb; -1 is the root itself. */
    fun openTrail(index: Int) {
        val current = mutableState.value
        val root = current.root ?: return
        open((listOf(root.path.trimEnd('/')) + current.trail.take(index + 1)).joinToString("/"))
    }

    /** Up one folder, or back to the roots from a root. Returns false at the roots (the picker should close). */
    fun up(): Boolean {
        val current = mutableState.value
        val folder = current.folder ?: return false
        if (current.roots.any { it.path == folder }) {
            listing?.cancel()
            mutableState.update { it.copy(folder = null, subfolders = emptyList(), loading = false) }
        } else {
            open(folder.substringBeforeLast('/'))
        }
        return true
    }

    /**
     * Ticks or unticks [path]. A folder and one inside it are separate targets, so both can be ticked. [alone]: only
     * one folder is asked for, so the one ticked before is not any more.
     */
    fun toggle(path: String, alone: Boolean = false) = mutableState.update {
        val others = if (alone) emptyList() else it.selected
        it.copy(selected = if (path in it.selected) it.selected - path else others + path)
    }

    /** Ticks a new folder [name] inside the open folder; nothing is created on disk until a move into it is applied. */
    fun create(name: String, alone: Boolean = false) {
        val folder = mutableState.value.folder ?: return
        val clean = name.replace("/", "").trim()
        if (clean.isEmpty()) return
        val path = "$folder/$clean"
        if (path !in mutableState.value.selected) toggle(path, alone)
    }
}
