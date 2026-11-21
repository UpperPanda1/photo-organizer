package org.rafee_m.photo.feature.organizer.folders

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folders_remove_body
import org.rafee_m.photo.feature.organizer.resources.folders_remove_cancel
import org.rafee_m.photo.feature.organizer.resources.folders_remove_confirm
import org.rafee_m.photo.feature.organizer.resources.folders_remove_title

/** Asks before removing [folder] from the session when [pendingMoves] photos are set to move into it. */
@Composable
fun RemoveFolderDialog(folder: TargetFolder, pendingMoves: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.folders_remove_title, folder.name)) },
        text = { Text(stringResource(Res.string.folders_remove_body, pendingMoves)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(OrganizerTestTags.CONFIRM_REMOVE_FOLDER)) {
                Text(stringResource(Res.string.folders_remove_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.folders_remove_cancel)) } },
    )
}
