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

/** What the add-folder dialog shows: storage roots, or the sub-folders of [folder]. */
data class FolderBrowserState(
    val roots: List<StorageRoot> = emptyList(),
    val folder: String? = null,
    val subfolders: List<String> = emptyList(),
)

/** Folder-only browsing for choosing a target folder. Reads one directory per step. */
class FolderBrowser(private val library: MediaLibrary, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(FolderBrowserState())
    val state: StateFlow<FolderBrowserState> = mutableState.asStateFlow()
    private var listing: Job? = null

    fun start() {
        listing?.cancel()
        mutableState.value = FolderBrowserState(roots = library.roots())
    }

    fun open(path: String) {
        listing?.cancel()
        mutableState.update { it.copy(folder = path, subfolders = emptyList()) }
        listing = scope.launch {
            val folders = library.list(path).filter { it.isFolder }.map { it.path }
            mutableState.update { it.copy(subfolders = folders) }
        }
    }

    /** Up one folder, or back to the roots from a root. */
    fun up() {
        val current = mutableState.value
        val folder = current.folder ?: return
        if (current.roots.any { it.path == folder }) start() else open(folder.substringBeforeLast('/'))
    }
}
