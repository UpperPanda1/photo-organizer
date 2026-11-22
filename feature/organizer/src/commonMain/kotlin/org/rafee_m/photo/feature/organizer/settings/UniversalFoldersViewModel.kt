package org.rafee_m.photo.feature.organizer.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.data.FolderStore
import org.rafee_m.photo.core.session.TargetFolder

/** The universal folders in their order, and every other known folder (in the order they were first used). */
data class UniversalFoldersState(val universal: List<TargetFolder>, val others: List<TargetFolder>)

/**
 * Holds Settings → Universal folders: the universal folders in their order and every other known folder; adding
 * (at the end), removing and moving one changes the stored order in one transaction
 * (`FolderStore.updateUniversal`). Writes are
 * not cancelled by leaving the screen.
 */
class UniversalFoldersViewModel(private val folders: FolderStore) : ViewModel() {
    val state: StateFlow<UniversalFoldersState?> = combine(folders.universal, folders.folders) { universal, all ->
        val chosen = universal.map { it.id }.toSet()
        // The library list can lag the universal one by an emission: never show an "other" folder as universal.
        UniversalFoldersState(
            universal = universal,
            others = all.filterNot { it.id in chosen }.map { it.copy(universal = false) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun add(folderId: Long) = change { ids -> if (folderId in ids) ids else ids + folderId }

    fun remove(folderId: Long) = change { ids -> ids - folderId }

    /** Moves [folderId] [by] places (−1 = up); nothing happens at either end. */
    fun move(folderId: Long, by: Int) = change { ids ->
        val from = ids.indexOf(folderId)
        val to = from + by
        if (from < 0 || to !in ids.indices) ids else ids.toMutableList().apply { add(to, removeAt(from)) }
    }

    /** Changes are written one after another, in the order made (a fair lock), not in a race for the database. */
    private val writing = Mutex()

    /** Applies [transform] to the stored order (not the screen's copy) in one transaction. */
    private fun change(transform: (List<Long>) -> List<Long>) {
        viewModelScope.launch {
            withContext(NonCancellable) { writing.withLock { folders.updateUniversal(transform) } }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
