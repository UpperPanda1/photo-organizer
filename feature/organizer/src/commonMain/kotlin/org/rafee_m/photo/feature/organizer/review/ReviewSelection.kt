package org.rafee_m.photo.feature.organizer.review

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.theme.folderAccent
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.review_delete
import org.rafee_m.photo.feature.organizer.resources.review_keep
import org.rafee_m.photo.feature.organizer.resources.review_move
import org.rafee_m.photo.feature.organizer.resources.review_selected
import org.rafee_m.photo.feature.organizer.resources.review_selection_clear
import org.rafee_m.photo.feature.organizer.resources.review_undecided

/**
 * Batch selection on the review screen: the selected photos' [ids] and what can be done with them. [onSetAll] adds
 * (or removes) a whole group; [onDecide] gives every selected photo a decision (a folder for a move) and ends the
 * selection.
 */
class ReviewSelection(
    val ids: Set<Long>,
    val onToggle: (Long) -> Unit,
    val onSetAll: (ids: List<Long>, selected: Boolean) -> Unit,
    val onClear: () -> Unit,
    val onDecide: (Decision, folderId: Long?) -> Unit,
) {
    /** True while any photo is selected: taps select instead of opening a photo's decision. */
    val active: Boolean get() = ids.isNotEmpty()
}

/** The top bar while photos are selected: how many, end selecting, and the four decisions for all of them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectionBar(selection: ReviewSelection, folders: List<TargetFolder>) {
    TopAppBar(
        title = { BarTitle(stringResource(Res.string.review_selected, selection.ids.size)) },
        navigationIcon = {
            IconButton(onClick = selection.onClear) {
                Icon(Icons.Rounded.Close, stringResource(Res.string.review_selection_clear))
            }
        },
        actions = {
            IconButton(
                onClick = { selection.onDecide(Decision.KEEP, null) },
                modifier = Modifier.testTag(OrganizerTestTags.BATCH_KEEP),
            ) { Icon(Icons.Rounded.Favorite, stringResource(Res.string.review_keep)) }
            IconButton(
                onClick = { selection.onDecide(Decision.DELETE, null) },
                modifier = Modifier.testTag(OrganizerTestTags.BATCH_DELETE),
            ) { Icon(Icons.Rounded.Delete, stringResource(Res.string.review_delete)) }
            MoveAction(folders) { folder -> selection.onDecide(Decision.MOVE, folder.id) }
            IconButton(
                onClick = { selection.onDecide(Decision.UNDECIDED, null) },
                modifier = Modifier.testTag(OrganizerTestTags.BATCH_UNDECIDED),
            ) { Icon(Icons.AutoMirrored.Rounded.HelpOutline, stringResource(Res.string.review_undecided)) }
        },
    )
}

/** Move: a menu of the session's folders (off when it has none). */
@Composable
private fun MoveAction(folders: List<TargetFolder>, onMove: (TargetFolder) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { open = true },
            enabled = folders.isNotEmpty(),
            modifier = Modifier.testTag(OrganizerTestTags.BATCH_MOVE),
        ) { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, stringResource(Res.string.review_move)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            folders.forEach { folder ->
                DropdownMenuItem(
                    text = { Text(folder.name) },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.DriveFileMove, null, tint = folderAccent(folder.colorIndex))
                    },
                    onClick = {
                        open = false
                        onMove(folder)
                    },
                )
            }
        }
    }
}
