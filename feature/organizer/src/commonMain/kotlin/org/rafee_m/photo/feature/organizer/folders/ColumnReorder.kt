package org.rafee_m.photo.feature.organizer.folders

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folders_drag
import org.rafee_m.photo.feature.organizer.resources.folders_move_down
import org.rafee_m.photo.feature.organizer.resources.folders_move_up

/**
 * Reordering a short column of rows by their drag handles. The dragged row follows the finger and takes the place of
 * a neighbour once it is past that neighbour's middle; the others move up or down. The new order is reported once, when
 * the finger lifts, and shown until the data shows it too ([settle]), so the old order never flashes back.
 */
@Stable
internal class ColumnReorder<K : Any> {
    /** The row being dragged, or null. */
    var dragging by mutableStateOf<K?>(null)
        private set

    /** How far the dragged row is drawn from its current slot, in pixels. */
    var offset by mutableFloatStateOf(0f)
        private set

    private var order by mutableStateOf<List<K>?>(null)
    private val tops = mutableMapOf<K, Float>()
    private val heights = mutableMapOf<K, Int>()

    /** [keys] (the data's order) in the order to show. */
    fun shown(keys: List<K>): List<K> = order?.takeIf { it.toSet() == keys.toSet() } ?: keys

    /** The data now shows [keys]: stop showing a finished drag's order once it matches (or is moot). */
    fun settle(keys: List<K>) {
        val shown = order ?: return
        if (dragging == null && (shown == keys || shown.toSet() != keys.toSet())) order = null
    }

    /** Row [key]'s slot. The dragged row's slot is tracked here instead (its measured place can include the drag). */
    fun placed(key: K, top: Float, height: Int) {
        if (key == dragging) return
        tops[key] = top
        heights[key] = height
    }

    fun start(key: K, keys: List<K>) {
        order = shown(keys)
        offset = 0f
        dragging = key
    }

    fun drag(by: Float) {
        val key = dragging ?: return
        offset += by
        swapIfPast(key)
    }

    /** The dragged row [key] takes its neighbour's place once its middle is past the neighbour's middle. */
    private fun swapIfPast(key: K) {
        val current = order.orEmpty()
        val index = current.indexOf(key)
        // The neighbour in the drag's direction, once both rows have been measured.
        val neighbour = current.getOrNull(if (offset > 0) index + 1 else index - 1)
            ?.takeIf { other -> listOf(key, other).all { it in tops && it in heights } } ?: return
        val top = tops.getValue(key)
        val height = heights.getValue(key)
        val otherTop = tops.getValue(neighbour)
        val otherHeight = heights.getValue(neighbour)
        val middle = top + offset + height / 2f
        val otherMiddle = otherTop + otherHeight / 2f
        val passed = if (offset > 0) middle > otherMiddle else middle < otherMiddle
        if (!passed) return
        // The row moves one slot: its slot shifts by the neighbour's height and the gap between them.
        val shift = if (offset > 0) otherTop + otherHeight - (top + height) else otherTop - top
        order = current.toMutableList().apply { add(indexOf(neighbour), removeAt(index)) }
        tops[key] = top + shift
        tops[neighbour] = if (offset > 0) top else top + height - otherHeight
        offset -= shift
    }

    /** Ends the drag; returns the new order when it differs from [keys], to be saved. */
    fun end(keys: List<K>): List<K>? {
        dragging = null
        offset = 0f
        return order?.takeIf { it != keys }.also { if (it == null) order = null }
    }
}

@Composable
internal fun <K : Any> rememberColumnReorder(): ColumnReorder<K> = remember { ColumnReorder() }

/**
 * A row's place in a [ColumnReorder]: measured, and drawn on top and following the finger while dragged. Call
 * [ColumnReorder.settle] after composing the rows.
 */
internal fun <K : Any> Modifier.reorderable(reorder: ColumnReorder<K>, key: K): Modifier = this
    .onPlaced { reorder.placed(key, it.positionInParent().y, it.size.height) }
    .zIndex(if (reorder.dragging == key) 1f else 0f)
    .graphicsLayer { translationY = if (reorder.dragging == key) reorder.offset else 0f }

/**
 * The drag handle (two bars) of row [key], named [name], among [keys] (the data's order, not the order shown during
 * a drag): dragging it reorders the rows and reports the new order to [onReorder] when the finger lifts. TalkBack
 * reads it as "drag to reorder" with "move up" / "move down" actions instead.
 */
@Composable
internal fun <K : Any> DragHandle(
    reorder: ColumnReorder<K>,
    key: K,
    keys: List<K>,
    name: String,
    onReorder: (List<K>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val moveUp = stringResource(Res.string.folders_move_up, name)
    val moveDown = stringResource(Res.string.folders_move_down, name)
    val currentKeys by rememberUpdatedState(keys)
    val report by rememberUpdatedState(onReorder)
    val index = keys.indexOf(key)
    val actions = buildList {
        if (index > 0) {
            add(
                CustomAccessibilityAction(moveUp) {
                    report(moved(keys, index, index - 1))
                    true
                },
            )
        }
        if (index in 0 until keys.lastIndex) {
            add(
                CustomAccessibilityAction(moveDown) {
                    report(moved(keys, index, index + 1))
                    true
                },
            )
        }
    }
    // Not a button (TalkBack would offer a tap that does nothing): a 48 dp drag target, with actions for TalkBack.
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics(mergeDescendants = true) { customActions = actions }
            .pointerInput(reorder, key) {
                detectVerticalDragGestures(
                    onDragStart = { reorder.start(key, currentKeys) },
                    onDragEnd = { reorder.end(currentKeys)?.let(report) },
                    onDragCancel = { reorder.end(currentKeys)?.let(report) },
                    onVerticalDrag = { change, amount ->
                        change.consume()
                        reorder.drag(amount)
                    },
                )
            },
    ) {
        Icon(Icons.Rounded.DragHandle, stringResource(Res.string.folders_drag, name))
    }
}

/** Settles [reorder] after each composition of rows showing [keys]. */
@Composable
internal fun <K : Any> SettleReorder(reorder: ColumnReorder<K>, keys: List<K>) {
    SideEffect { reorder.settle(keys) }
}

private fun <K> moved(keys: List<K>, from: Int, to: Int): List<K> =
    keys.toMutableList().apply { add(to, removeAt(from)) }
