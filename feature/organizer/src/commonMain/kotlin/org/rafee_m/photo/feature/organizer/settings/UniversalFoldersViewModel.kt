package org.rafee_m.photo.feature.organizer.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.data.FolderStore
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.written
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.folders.FolderBrowser

/**
 * Holds Settings → Universal folders: the universal folders in their order (null until read). Adding (at the end, from
 * the folder picker), removing and reordering change the stored order in one transaction each
 * (`FolderStore.updateUniversal`), one after another; writes are not cancelled by leaving the screen.
 */
class UniversalFoldersViewModel(private val folders: FolderStore, library: MediaLibrary) : ViewModel() {
    val state: StateFlow<List<TargetFolder>?> =
        folders.universal.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /** Browsing for the folder picker. */
    val folderBrowser = FolderBrowser(library, viewModelScope)

    /** Adds the picked folders at the end, in order; ones already universal stay where they are. */
    fun add(paths: List<String>) = write {
        val ids = paths.map { folders.add(it).id }
        folders.updateUniversal { current -> current + ids.filterNot { it in current }.distinct() }
    }

    fun remove(folderId: Long) = write { folders.updateUniversal { it - folderId } }

    /** The order [folderIds] (a drag); ignored if the folders changed meanwhile, so a removed one never returns. */
    fun reorder(folderIds: List<Long>) = write {
        folders.updateUniversal { current -> if (folderIds.toSet() == current.toSet()) folderIds else current }
    }

    /** Changes are written one after another, in the order made (a fair lock), not in a race for the database. */
    private val writing = Mutex()

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { withContext(NonCancellable) { writing.withLock { written(block) } } }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
