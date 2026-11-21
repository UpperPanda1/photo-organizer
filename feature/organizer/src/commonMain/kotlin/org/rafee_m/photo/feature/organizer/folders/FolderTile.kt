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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.theme.folderColors
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folders_remove

private const val HOVER_SCALE = 1.1f

/** What the folder tiles do: which one shows its close button, and the tap / long-press / close callbacks. */
internal class TileActions(
    val editing: Long?,
    val onTap: (TargetFolder) -> Unit,
    val onLongPress: (TargetFolder) -> Unit,
    val onRemove: (TargetFolder) -> Unit,
)

@Composable
internal fun FolderTile(
    folder: TargetFolder,
    targets: DropTargets,
    actions: TileActions,
    modifier: Modifier,
    compact: Boolean,
) {
    val colors = folderColors(folder.colorIndex)
    val hovered = targets.hovered == folder.id
    val editing = actions.editing == folder.id
    val latest by rememberUpdatedState(actions)
    DisposableEffect(folder.id) { onDispose { targets.unregister(folder.id) } }
    Box(modifier) {
        Surface(
            shape = RoundedCornerShape(if (compact) 20.dp else 16.dp),
            color = colors.container,
            contentColor = colors.content,
            border = if (hovered || editing) BorderStroke(2.dp, colors.content) else null,
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { targets.register(folder.id, it.boundsInRoot()) }
                .graphicsLayer {
                    val scale = if (hovered) HOVER_SCALE else 1f
                    scaleX = scale
                    scaleY = scale
                }
                .tileGestures(onTap = { latest.onTap(folder) }, onLongPress = { latest.onLongPress(folder) })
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
 * Tap and long press on a folder tile in one gesture handler, so a long press is never also a tap and a sideways
 * movement before the long press is left to the row or pager to scroll. Also offers both as accessibility actions.
 *
 * The gesture handler is keyed on nothing, so a recomposition (the tray redraws as soon as a long press highlights the
 * tile) never restarts it mid-touch; [onTap] and [onLongPress] must therefore read the latest callbacks themselves.
 */
private fun Modifier.tileGestures(onTap: () -> Unit, onLongPress: () -> Unit): Modifier =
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
                // Nothing else may act on the rest of this touch (no tap on release, no scroll).
                do {
                    val event = awaitPointerEvent()
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    }
