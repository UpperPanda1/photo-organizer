package org.rafee_m.photo.feature.organizer.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.data.FolderStore
import org.rafee_m.photo.core.session.TargetFolder

/** The universal folders in their order, and every other known folder (in the order they were first used). */
data class UniversalFoldersState(val universal: List<TargetFolder>, val others: List<TargetFolder>)

/**
 * Holds Settings → Universal folders: the universal folders in their order and every other known folder; adding
 * (at the end), removing and moving one writes the whole order in one step (`FolderStore.setUniversal`). Writes are
 * not cancelled by leaving the screen.
 */
class UniversalFoldersViewModel(private val folders: FolderStore) : ViewModel() {
    val state: StateFlow<UniversalFoldersState?> = combine(folders.universal, folders.folders) { universal, all ->
        val chosen = universal.map { it.id }.toSet()
        UniversalFoldersState(universal = universal, others = all.filterNot { it.id in chosen })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun add(folderId: Long) = change { ids -> if (folderId in ids) ids else ids + folderId }

    fun remove(folderId: Long) = change { ids -> ids - folderId }

    /** Moves [folderId] [by] places (−1 = up); nothing happens at either end. */
    fun move(folderId: Long, by: Int) = change { ids ->
        val from = ids.indexOf(folderId)
        val to = from + by
        if (from < 0 || to !in ids.indices) ids else ids.toMutableList().apply { add(to, removeAt(from)) }
    }

    /** Reads the current order from the store (not the screen's copy, which may lag a write behind). */
    private fun change(transform: (List<Long>) -> List<Long>) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                val ids = folders.universalFolders().map { it.id }
                val changed = transform(ids)
                if (changed != ids) folders.setUniversal(changed)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
