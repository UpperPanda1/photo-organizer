package org.rafee_m.photo.feature.organizer.folders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.theme.folderColors
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folders_remove

private const val HOVER_SCALE = 1.1f

/** What the folder tiles do: which one shows its close button, and the tap / long-press / close callbacks. */
@Suppress("LongParameterList") // one callback per tile action; grouping them is the point
internal class TileActions(
    val editing: Long?,
    /** The folder being dragged to a new place, if any: it follows the finger. */
    val dragging: Long?,
    val onTap: (TargetFolder) -> Unit,
    val onLongPress: (TargetFolder) -> Unit,
    val onRemove: (TargetFolder) -> Unit,
    /** A long-pressed folder starts moving; the point is where the finger holds it, in the tile. */
    val onDragStart: (TargetFolder, Offset) -> Unit,
    /** The finger while dragging, in root coordinates. */
    val onDrag: (Offset) -> Unit,
    val onDragEnd: () -> Unit,
)

/** A point that changes without recomposing anything (read in gesture code and graphics layers). */
internal class MutablePoint {
    var value = Offset.Zero
}

@Composable
internal fun FolderTile(
    folder: TargetFolder,
    targets: DropTargets,
    actions: TileActions,
    /** Where the finger holds the dragged tile (set by the tray when a drag starts). */
    grab: MutablePoint,
    modifier: Modifier,
    compact: Boolean,
) {
    val colors = folderColors(folder.colorIndex)
    val hovered = targets.hovered == folder.id
    val editing = actions.editing == folder.id
    val dragged = actions.dragging == folder.id
    // The gesture handler outlives recompositions (it is never restarted mid-touch), so it reads these when called.
    val latest by rememberUpdatedState(actions)
    val current by rememberUpdatedState(folder)
    val origin = remember { MutablePoint() }
    DisposableEffect(folder.id) { onDispose { targets.unregister(folder.id) } }
    Box(if (dragged) modifier.zIndex(1f) else modifier) {
        Surface(
            shape = RoundedCornerShape(if (compact) 20.dp else 16.dp),
            color = colors.container,
            contentColor = colors.content,
            border = if (hovered || editing) BorderStroke(2.dp, colors.content) else null,
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned {
                    targets.register(folder.id, it.boundsInRoot())
                    origin.value = it.positionInRoot()
                }
                // Before the graphics layer: positions are read in the tile's untransformed layout, so a dragged
                // tile moving with the finger does not move the coordinates it is read in.
                .tileGestures(
                    onTap = { latest.onTap(current) },
                    onLongPress = { latest.onLongPress(current) },
                    onDragStart = { grab -> latest.onDragStart(current, grab) },
                    onDrag = { finger -> latest.onDrag(origin.value + finger) },
                    onDragEnd = { latest.onDragEnd() },
                )
                .graphicsLayer {
                    val scale = if (hovered || dragged) HOVER_SCALE else 1f
                    scaleX = scale
                    scaleY = scale
                    if (dragged) {
                        // Follows the finger, held where it was picked up (graphics layer only: no recomposition).
                        val finger = targets.reordering
                        val slot = targets.boundsOf(folder.id)
                        if (finger != null && slot != null) {
                            val moved = finger - grab.value - slot.topLeft
                            translationX = moved.x
                            translationY = moved.y
                        }
                    }
                }
                .testTag(OrganizerTestTags.folderTile(folder.id)),
        ) {
            TileContent(folder, compact)
        }
        if (editing) {
            RemoveButton(
                folder,
                { actions.onRemove(folder) },
                Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp),
            )
        }
    }
}

@Composable
private fun TileContent(folder: TargetFolder, compact: Boolean) {
    if (compact) {
        // Chip: colour dot (a star for a universal folder) + one-line name.
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
            FolderMark(folder)
            Box(Modifier.width(6.dp))
            Text(
                folder.name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        // Grid tile: narrow, so the tile colour alone marks the folder and the name gets two lines; a universal
        // folder has a small star in the corner.
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                folder.name,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (folder.universal) FolderMark(folder, Modifier.align(Alignment.TopEnd).padding(top = 4.dp))
        }
    }
}

/** The small close button on a long-pressed tile. */
@Composable
private fun RemoveButton(folder: TargetFolder, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        modifier = modifier.size(20.dp).clickable(onClick = onClick).testTag(OrganizerTestTags.folderRemove(folder.id)),
    ) {
        Icon(
            Icons.Rounded.Close,
            stringResource(Res.string.folders_remove, folder.name),
            modifier = Modifier.padding(3.dp),
        )
    }
}

/**
 * Tap, long press and long-press-then-drag on a folder tile in one gesture handler, so a long press is never also a
 * tap and a sideways movement before the long press is left to the row or pager to scroll. Tap and long press are
 * also offered as accessibility actions. Positions are in the tile's own layout ([onDragStart]: where it is held).
 *
 * The handler is keyed on nothing, and Compose keeps a running handler across recompositions (it restarts only for
 * new keys), so the tray redrawing as soon as a long press highlights the tile never cancels the touch; the callbacks
 * must therefore read the latest values themselves.
 */
@Suppress("LongParameterList") // one callback per stage of the gesture
private fun Modifier.tileGestures(
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
): Modifier =
    semantics {
        role = Role.Button
        onClick {
            onTap()
            true
        }
        onLongClick {
            onLongPress()
            true
        }
    }.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val held = awaitLongPressOrCancellation(down.id)
            if (held == null) {
                // Lifted before the long-press time: a tap. Moved too far: a scroll, handled by the row or pager.
                val up = currentEvent.changes.firstOrNull { it.id == down.id }
                if (up != null && up.changedToUp() && !up.isConsumed) {
                    up.consume()
                    onTap()
                }
            } else {
                held.consume()
                onLongPress()
                // The rest of this touch is ours (no tap on release, no scroll): moving past the touch slop drags.
                var dragging = false
                var moved = Offset.Zero
                try {
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == held.id }
                        if (change != null && change.pressed) {
                            moved += change.positionChange()
                            if (!dragging && moved.getDistance() > viewConfiguration.touchSlop) {
                                dragging = true
                                onDragStart(held.position)
                            }
                            if (dragging) onDrag(change.position)
                        }
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                } finally {
                    if (dragging) onDragEnd()
                }
            }
        }
    }
