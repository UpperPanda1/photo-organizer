package org.rafee_m.photo.feature.organizer.picker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.designsystem.component.DelayedProgress
import org.rafee_m.photo.core.media.formatSize
import org.rafee_m.photo.core.media.thumbnailModel
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.access_body
import org.rafee_m.photo.feature.organizer.resources.access_button
import org.rafee_m.photo.feature.organizer.resources.access_title
import org.rafee_m.photo.feature.organizer.resources.picker_close
import org.rafee_m.photo.feature.organizer.resources.picker_empty_folder
import org.rafee_m.photo.feature.organizer.resources.picker_found_nothing
import org.rafee_m.photo.feature.organizer.resources.picker_not_read
import org.rafee_m.photo.feature.organizer.resources.picker_photos
import org.rafee_m.photo.feature.organizer.resources.picker_scanning
import org.rafee_m.photo.feature.organizer.resources.picker_select_this_folder
import org.rafee_m.photo.feature.organizer.resources.picker_sort
import org.rafee_m.photo.feature.organizer.resources.picker_up
import org.rafee_m.photo.feature.organizer.resources.picker_videos

private val ThumbnailSize = 48.dp
private val ThumbnailShape = RoundedCornerShape(8.dp)

/**
 * Custom picker for a new session: browse storage (each folder's list in the order chosen above it), tick
 * folders and single photos, choose the media types; then ([PickerStep.FOLDERS], see [FolderStep]) the folders to
 * sort into, and start. Asks for storage access first when [hasAccess] is false. With [showThumbnails] photos and
 * videos show a small preview instead of their type icon. Stateless.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewSessionScreen(
    state: NewSessionState,
    hasAccess: Boolean,
    actions: NewSessionActions,
    modifier: Modifier = Modifier,
    showThumbnails: Boolean = false,
    purpose: PickerPurpose = PickerPurpose.SORT,
) {
    if (state.step == PickerStep.FOLDERS) {
        FolderStep(state, actions, modifier)
        return
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        state.folder?.substringAfterLast('/') ?: stringResource(purpose.title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (state.folder == null) {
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
                    if (state.folder != null) {
                        val selected = state.isSelected(state.folder)
                        TextButton(onClick = actions.onToggleCurrentFolder) {
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null)
                            Text(stringResource(Res.string.picker_select_this_folder))
                        }
                    }
                },
            )
        },
        bottomBar = { if (hasAccess) SelectionPanel(state, actions, purpose) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                !hasAccess -> AccessRequest(actions.onRequestAccess)
                state.folder == null -> StorageRootList(state.roots, actions.onOpenRoot)
                else -> FolderList(state, actions, showThumbnails)
            }
        }
    }
}

@Composable
private fun AccessRequest(onRequestAccess: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Rounded.FolderOpen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(Res.string.access_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.access_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRequestAccess, modifier = Modifier.testTag(OrganizerTestTags.GRANT_ACCESS_BUTTON)) {
            Text(stringResource(Res.string.access_button))
        }
    }
}

@Composable
private fun FolderList(state: NewSessionState, actions: NewSessionActions, showThumbnails: Boolean) {
    Column(Modifier.fillMaxSize()) {
        // The list's order sits right above it, at the end of the breadcrumb: the top bar keeps room for the name.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Breadcrumb(state.trail, actions.onOpenTrail, Modifier.weight(1f))
            SortAction(state.sort, actions.onSort)
        }
        // Each folder gets its own list (and scroll position), starting at the top.
        key(state.folder) {
            when {
                state.loading && state.entries.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    DelayedProgress()
                }
                state.entries.isEmpty() -> Text(
                    stringResource(Res.string.picker_empty_folder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
                else -> LazyColumn(Modifier.fillMaxSize().testTag(OrganizerTestTags.PICKER_LIST)) {
                    // Folder and file rows differ in shape; the content type lets rows of the same kind be reused.
                    items(state.entries, key = { it.path }, contentType = { it.isFolder }) { entry ->
                        EntryRow(entry, state, actions, showThumbnails)
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: FolderEntry, state: NewSessionState, actions: NewSessionActions, showThumbnails: Boolean) {
    val ticked = state.isIncluded(entry.path)
    // Something inside a ticked folder is included already; it cannot be unticked on its own.
    val insideTicked = ticked && !state.isSelected(entry.path)
    ListItem(
        headlineContent = { Text(entry.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = if (entry.isFolder) null else ({ Text(formatSize(entry.sizeBytes)) }),
        leadingContent = {
            if (showThumbnails && !entry.isFolder) EntryThumbnail(entry) else EntryIcon(entry)
        },
        trailingContent = {
            Checkbox(
                checked = ticked,
                onCheckedChange = { actions.onToggle(entry) },
                enabled = !insideTicked,
                modifier = Modifier.testTag(OrganizerTestTags.PICKER_CHECKBOX),
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = if (ticked) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        modifier = Modifier.clickable { actions.onOpen(entry) }.testTag(OrganizerTestTags.PICKER_ROW),
    )
}

@Composable
private fun EntryIcon(entry: FolderEntry, modifier: Modifier = Modifier) {
    Icon(
        when (entry.type) {
            null -> Icons.Rounded.Folder
            MediaType.PHOTO -> Icons.Rounded.Image
            MediaType.VIDEO -> Icons.Rounded.Movie
        },
        contentDescription = null,
        tint = if (entry.isFolder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/**
 * A photo's or video's preview, decoded at this small size ([thumbnailModel]: the system's thumbnail where there is
 * one; kept only in the memory cache). Its type icon shows until the preview arrives, and stays if there is none.
 */
@Composable
private fun EntryThumbnail(entry: FolderEntry) {
    var shown by remember(entry.path) { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(ThumbnailSize)
            .clip(ThumbnailShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .testTag(OrganizerTestTags.PICKER_THUMBNAIL),
    ) {
        if (!shown) EntryIcon(entry)
        AsyncImage(
            model = thumbnailModel(entry.path),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { shown = true },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun SelectionPanel(state: NewSessionState, actions: NewSessionActions, purpose: PickerPurpose) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 12.dp)) {
            if (state.selected.isEmpty()) {
                Text(
                    stringResource(purpose.nothingSelected),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            } else {
                SelectedChips(state.selected, key = { it.path }, name = { it.name }, onRemove = actions.onToggle)
            }
            val problem = when {
                state.failure == PickerFailure.NOT_READ -> Res.string.picker_not_read
                state.foundNothing -> Res.string.picker_found_nothing
                else -> null
            }
            if (problem != null) {
                Text(
                    stringResource(problem),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            ) {
                MediaChip(stringResource(Res.string.picker_photos), MediaType.PHOTO, state, actions)
                MediaChip(stringResource(Res.string.picker_videos), MediaType.VIDEO, state, actions)
            }
            Button(
                onClick = actions.onNext,
                enabled = state.canContinue(purpose),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag(OrganizerTestTags.NEXT_BUTTON),
            ) {
                if (state.creating) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.picker_scanning))
                } else {
                    Text(stringResource(purpose.mainButton))
                }
            }
        }
    }
}

@Composable
private fun MediaChip(label: String, type: MediaType, state: NewSessionState, actions: NewSessionActions) {
    val on = type in state.mediaTypes
    FilterChip(
        selected = on,
        onClick = { actions.onMediaType(type, !on) },
        label = { Text(label) },
        leadingIcon = if (on) ({ Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }) else null,
    )
}

/** Button at the end of the breadcrumb that changes the order of the folder's list below it (not the session's). */
@Composable
private fun SortAction(current: PickerSort, onSort: (PickerSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.testTag(OrganizerTestTags.SORT_BUTTON)) {
            Icon(Icons.AutoMirrored.Rounded.Sort, stringResource(Res.string.picker_sort))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            PickerSort.entries.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(stringResource(choice.label)) },
                    onClick = {
                        open = false
                        onSort(choice)
                    },
                    leadingIcon = if (choice == current) ({ Icon(Icons.Rounded.Check, null) }) else null,
                )
            }
        }
    }
}
