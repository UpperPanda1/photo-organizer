package org.rafee_m.photo.feature.organizer.folders

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.ColumnReorder
import org.rafee_m.photo.core.designsystem.component.DragHandle
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folders_drag
import org.rafee_m.photo.feature.organizer.resources.folders_move_down
import org.rafee_m.photo.feature.organizer.resources.folders_move_up

/** The drag handle of folder [name]'s row, with the organizer's words for TalkBack. */
@Suppress("LongParameterList") // The row, its list, its name and where the new order goes.
@Composable
internal fun <K : Any> FolderDragHandle(
    reorder: ColumnReorder<K>,
    key: K,
    keys: List<K>,
    name: String,
    onReorder: (List<K>) -> Unit,
    modifier: Modifier = Modifier,
) {
    DragHandle(
        reorder = reorder,
        key = key,
        keys = keys,
        label = stringResource(Res.string.folders_drag, name),
        moveUp = stringResource(Res.string.folders_move_up, name),
        moveDown = stringResource(Res.string.folders_move_down, name),
        onReorder = onReorder,
        modifier = modifier,
    )
}
