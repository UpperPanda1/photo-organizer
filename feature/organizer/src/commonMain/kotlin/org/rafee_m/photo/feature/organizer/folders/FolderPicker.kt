package org.rafee_m.photo.feature.organizer.folders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.DelayedProgress
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.picker.Breadcrumb
import org.rafee_m.photo.feature.organizer.picker.SelectedChips
import org.rafee_m.photo.feature.organizer.picker.StorageRootList
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folders_add_action
import org.rafee_m.photo.feature.organizer.resources.folders_create_note
import org.rafee_m.photo.feature.organizer.resources.folders_new_here
import org.rafee_m.photo.feature.organizer.resources.folders_new_name
import org.rafee_m.photo.feature.organizer.resources.folders_picker_title
import org.rafee_m.photo.feature.organizer.resources.organizer_cancel
import org.rafee_m.photo.feature.organizer.resources.picker_add_folder
import org.rafee_m.photo.feature.organizer.resources.picker_close
import org.rafee_m.photo.feature.organizer.resources.picker_select_this_folder
import org.rafee_m.photo.feature.organizer.resources.picker_up

/**
 * Choose folders to sort into, the same way photos are chosen in the new-session picker: browse storage, tick as
 * many folders as wanted (in any folders), or name a new one; then add them all at once. Stateless.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderPicker(
    state: FolderBrowserState,
    actions: FolderPickerActions,
    modifier: Modifier = Modifier,
    mode: FolderPickerMode = FolderPickerMode.TARGETS,
) {
    var naming by rememberSaveable(state.folder) { mutableStateOf(false) }
    val folder = state.folder
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        folder?.substringAfterLast('/') ?: stringResource(Res.string.folders_picker_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (folder == null) {
                        IconButton(onClick = actions.onClose) {
                            Icon(Icons.Rounded.Close, stringResource(Res.string.picker_close))
                        }
                    } else {
                        IconButton(onClick = actions.onUp) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.picker_up))
                        }
                    }
                },
                actions = {
                    if (folder != null) {
                        TextButton(onClick = { actions.onToggle(folder) }) {
                            if (folder in state.selected) Icon(Icons.Rounded.Check, contentDescription = null)
                            Text(stringResource(Res.string.picker_select_this_folder))
                        }
                    }
                },
            )
        },
        bottomBar = { ChosenPanel(state, actions, mode) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (folder == null) {
                StorageRootList(state.roots) { actions.onOpen(it.path) }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Breadcrumb(state.trail, actions.onOpenTrail)
                    // Each folder gets its own list (and scroll position), starting at the top.
                    key(folder) { Subfolders(state, actions, mode, onNew = { naming = true }) }
                }
            }
        }
    }
    if (naming) {
        NewFolderDialog(
            onCreate = {
                actions.onCreate(it)
                naming = false
            },
            onDismiss = { naming = false },
        )
    }
}

@Composable
private fun Subfolders(
    state: FolderBrowserState,
    actions: FolderPickerActions,
    mode: FolderPickerMode,
    onNew: () -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize()) {
        // A new, empty folder is a place to move photos to, never one to look in.
        if (mode == FolderPickerMode.TARGETS) {
            item {
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.folders_new_here)) },
                    leadingContent = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onNew).testTag(OrganizerTestTags.FOLDER_PICKER_NEW),
                )
            }
        }

        when {
            state.loading && state.subfolders.isEmpty() -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { DelayedProgress() }
            }
            state.subfolders.isEmpty() -> item {
                Text(
                    stringResource(mode.noFolders),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            }
            else -> items(state.subfolders, key = { it }) { path ->
                SubfolderRow(path, ticked = path in state.selected, actions)
            }
        }
    }
}

@Composable
private fun SubfolderRow(path: String, ticked: Boolean, actions: FolderPickerActions) {
    ListItem(
        headlineContent = { Text(path.substringAfterLast('/'), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingContent = { Icon(Icons.Rounded.Folder, null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = {
            Checkbox(
                checked = ticked,
                onCheckedChange = { actions.onToggle(path) },
                modifier = Modifier.testTag(OrganizerTestTags.FOLDER_PICKER_CHECKBOX),
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = if (ticked) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        modifier = Modifier.clickable { actions.onOpen(path) }.testTag(OrganizerTestTags.FOLDER_PICKER_ROW),
    )
}

/** The ticked folders as chips, and the button that adds them. */
@Composable
private fun ChosenPanel(state: FolderBrowserState, actions: FolderPickerActions, mode: FolderPickerMode) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 12.dp)) {
            if (state.selected.isEmpty()) {
                Text(
                    stringResource(mode.nothingTicked),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            } else {
                SelectedChips(
                    state.selected,
                    key = { it },
                    name = { it.substringAfterLast('/') },
                    onRemove = actions.onToggle,
                )
            }
            Button(
                onClick = actions.onDone,
                enabled = state.selected.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)
                    .testTag(OrganizerTestTags.FOLDER_PICKER_DONE),
            ) {
                Text(stringResource(Res.string.picker_add_folder))
            }
        }
    }
}

/** Names a new folder; it is created on disk only when a move into it is applied. */
@Composable
private fun NewFolderDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.folders_new_here)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.replace("/", "") },
                    label = { Text(stringResource(Res.string.folders_new_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag(OrganizerTestTags.FOLDER_PICKER_NEW_NAME),
                )
                Text(
                    stringResource(Res.string.folders_create_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name.trim()) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag(OrganizerTestTags.FOLDER_PICKER_CREATE),
            ) { Text(stringResource(Res.string.folders_add_action)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.organizer_cancel)) } },
    )
}
