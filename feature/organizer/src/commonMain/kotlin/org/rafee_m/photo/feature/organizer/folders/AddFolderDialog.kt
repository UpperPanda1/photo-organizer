package org.rafee_m.photo.feature.organizer.folders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folders_add_action
import org.rafee_m.photo.feature.organizer.resources.folders_add_title
import org.rafee_m.photo.feature.organizer.resources.folders_create_note
import org.rafee_m.photo.feature.organizer.resources.folders_new_here
import org.rafee_m.photo.feature.organizer.resources.folders_new_name
import org.rafee_m.photo.feature.organizer.resources.folders_use_this
import org.rafee_m.photo.feature.organizer.resources.organizer_cancel
import org.rafee_m.photo.feature.organizer.resources.picker_internal_storage
import org.rafee_m.photo.feature.organizer.resources.picker_up

/**
 * Pick an existing folder, or name a new one inside the folder being shown. Nothing is created on disk here:
 * a new folder is made when a move into it is applied.
 */
@Composable
fun AddFolderDialog(
    state: FolderBrowserState,
    onOpen: (String) -> Unit,
    onUp: () -> Unit,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by rememberSaveable(state.folder) { mutableStateOf<String?>(null) }
    val folder = state.folder
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (folder != null) {
                    IconButton(onClick = onUp) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.picker_up))
                    }
                }
                Text(
                    folder?.substringAfterLast('/') ?: stringResource(Res.string.folders_add_title),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        text = {
            Column {
                val name = newName
                if (name != null) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { newName = it.replace("/", "") },
                        label = { Text(stringResource(Res.string.folders_new_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        stringResource(Res.string.folders_create_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        if (folder == null) {
                            items(state.roots, key = { it.path }) { root ->
                                val label = root.label.ifBlank { stringResource(Res.string.picker_internal_storage) }
                                RootRow(label, root.removable) { onOpen(root.path) }
                            }
                        } else {
                            item {
                                ListItem(
                                    headlineContent = { Text(stringResource(Res.string.folders_new_here)) },
                                    leadingContent = { Icon(Icons.Rounded.CreateNewFolder, null) },
                                    modifier = Modifier.clickable { newName = "" },
                                )
                            }
                            items(state.subfolders, key = { it }) { path ->
                                ListItem(
                                    headlineContent = { Text(path.substringAfterLast('/'), maxLines = 1) },
                                    leadingContent = {
                                        Icon(Icons.Rounded.Folder, null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    modifier = Modifier.clickable { onOpen(path) },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val name = newName
            when {
                name != null -> TextButton(
                    onClick = { onAdd("$folder/${name.trim()}") },
                    enabled = name.isNotBlank(),
                ) { Text(stringResource(Res.string.folders_add_action)) }
                folder != null -> TextButton(
                    onClick = { onAdd(folder) },
                    modifier = Modifier.testTag(OrganizerTestTags.USE_FOLDER),
                ) { Text(stringResource(Res.string.folders_use_this)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.organizer_cancel)) } },
    )
}

@Composable
private fun RootRow(label: String, removable: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label) },
        leadingContent = { Icon(if (removable) Icons.Rounded.SdCard else Icons.Rounded.PhoneAndroid, null) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
