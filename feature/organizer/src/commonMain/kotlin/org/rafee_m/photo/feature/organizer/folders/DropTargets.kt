package org.rafee_m.photo.feature.organizer.folders

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/**
 * Where the folder tiles are on screen, and where the finger carrying a photo is. Shared by the tray (which
 * registers tiles and highlights the hovered one) and the deck (which moves the finger and drops).
 * All positions are in root (window) coordinates.
 */
@Stable
class DropTargets {
    private val tiles = mutableStateMapOf<Long, Rect>()

    /** The whole tray band: releasing a card here never counts as keep or delete. */
    var trayBounds by mutableStateOf(Rect.Zero)

    /** The finger while a card is being dragged; null otherwise. */
    var finger by mutableStateOf<Offset?>(null)

    /** The folder tile under the finger, if any. Changes only when the finger enters or leaves a tile. */
    val hovered: Long? by derivedStateOf {
        val position = finger ?: return@derivedStateOf null
        tiles.entries.firstOrNull { it.value.contains(position) }?.key
    }

    /** True while the finger is over the tray band. */
    val overTray: Boolean by derivedStateOf { finger?.let { trayBounds.contains(it) } == true }

    /** The finger while a long-pressed folder is dragged to a new place in the tray; null otherwise. */
    var reordering by mutableStateOf<Offset?>(null)

    /** The tile under [reordering] (possibly the dragged one itself). Changes only when the finger enters a tile. */
    val reorderOver: Long? by derivedStateOf {
        val position = reordering ?: return@derivedStateOf null
        tiles.entries.firstOrNull { it.value.contains(position) }?.key
    }

    /** Where tile [folderId] is laid out (before any drag translation), if it is on screen. */
    fun boundsOf(folderId: Long): Rect? = tiles[folderId]

    /** True while at least one folder tile is on screen to drop onto (none: tray collapsed, or no folders). */
    val hasTiles: Boolean get() = tiles.isNotEmpty()

    fun register(folderId: Long, bounds: Rect) {
        tiles[folderId] = bounds
    }

    fun unregister(folderId: Long) {
        tiles.remove(folderId)
    }
}
