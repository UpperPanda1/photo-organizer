package org.rafee_m.photo.feature.organizer.folders

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import org.rafee_m.photo.core.session.TargetFolder

/**
 * [order] with [moving] taken out and put where [over] is, so the dragged folder takes the place of the folder under
 * the finger and the others close up. Unchanged when either is not in [order] or they are the same.
 */
internal fun reordered(order: List<Long>, moving: Long, over: Long): List<Long> {
    val from = order.indexOf(moving)
    val to = order.indexOf(over)
    if (from < 0 || to < 0 || from == to) return order
    return order.toMutableList().apply { add(to, removeAt(from)) }
}

/**
 * A folder being dragged to a new place in the tray. The new order is shown at once and kept after the drag until
 * the saved folders show it too ([settle]), so the old order never flashes back in between.
 */
@Stable
internal class ReorderState {
    /** The folder being dragged, or null. */
    var dragging by mutableStateOf<Long?>(null)
        private set

    /** The order shown while (and just after) dragging, or null to show the folders as saved. */
    private var order by mutableStateOf<List<Long>?>(null)

    /** Where the finger holds the dragged tile. */
    val grab = MutablePoint()

    /** The tile the finger was last over: only entering another tile moves the folder (see [over]). */
    private var lastOver: Long? = null

    fun start(folderId: Long, ids: List<Long>, at: Offset) {
        grab.value = at
        order = ids
        lastOver = folderId
        dragging = folderId
    }

    /**
     * The finger is over tile [folderId] (null: none): when it has just entered it, the dragged folder takes its
     * place. Staying over the same tile changes nothing: tile bounds are updated only by the next layout, so a tile
     * that has just moved away can still be reported under the finger, and acting on it again would swap back.
     */
    fun over(folderId: Long?) {
        val moving = dragging
        val current = order
        if (moving == null || current == null || folderId == lastOver) return
        lastOver = folderId
        if (folderId != null) order = reordered(current, moving, folderId)
    }

    /** Ends the drag. Returns the new order when it differs from the saved [ids], to be saved; else null. */
    fun end(ids: List<Long>): List<Long>? {
        dragging = null
        val result = order?.takeIf { it != ids }
        if (result == null) order = null
        return result
    }

    /** The saved folders are now [ids]: stop showing a finished drag's order once they match it (or it is moot). */
    fun settle(ids: List<Long>) {
        val shown = order ?: return
        if (dragging == null && (shown == ids || shown.toSet() != ids.toSet())) order = null
    }

    /** [folders] in the order to show. */
    fun arrange(folders: List<TargetFolder>): List<TargetFolder> {
        val shown = order ?: return folders
        val byId = folders.associateBy { it.id }
        return shown.mapNotNull { byId[it] } + folders.filter { it.id !in shown }
    }
}
