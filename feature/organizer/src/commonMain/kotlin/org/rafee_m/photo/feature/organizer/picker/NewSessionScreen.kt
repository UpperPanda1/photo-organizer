package org.rafee_m.photo.feature.organizer.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.formatSize
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.access_body
import org.rafee_m.photo.feature.organizer.resources.access_button
import org.rafee_m.photo.feature.organizer.resources.access_title
import org.rafee_m.photo.feature.organizer.resources.picker_close
import org.rafee_m.photo.feature.organizer.resources.picker_empty_folder
import org.rafee_m.photo.feature.organizer.resources.picker_found_nothing
import org.rafee_m.photo.feature.organizer.resources.picker_internal_storage
import org.rafee_m.photo.feature.organizer.resources.picker_next
import org.rafee_m.photo.feature.organizer.resources.picker_nothing_selected
import org.rafee_m.photo.feature.organizer.resources.picker_photos
import org.rafee_m.photo.feature.organizer.resources.picker_remove
import org.rafee_m.photo.feature.organizer.resources.picker_scanning
import org.rafee_m.photo.feature.organizer.resources.picker_sd_card
import org.rafee_m.photo.feature.organizer.resources.picker_select_this_folder
import org.rafee_m.photo.feature.organizer.resources.picker_selected_count
import org.rafee_m.photo.feature.organizer.resources.picker_sort
import org.rafee_m.photo.feature.organizer.resources.picker_title
import org.rafee_m.photo.feature.organizer.resources.picker_up
import org.rafee_m.photo.feature.organizer.resources.picker_videos

/**
 * Custom picker for a new session: browse storage, tick folders and single photos, choose the media types and
 * the order; then ([PickerStep.FOLDERS], see [FolderStep]) the folders to sort into, and start. Asks for storage
 * access first when [hasAccess] is false. Stateless.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewSessionScreen(
    state: NewSessionState,
    hasAccess: Boolean,
    actions: NewSessionActions,
    modifier: Modifier = Modifier,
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
                        state.folder?.substringAfterLast('/') ?: stringResource(Res.string.picker_title),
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
        bottomBar = { if (hasAccess) SelectionPanel(state, actions) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                !hasAccess -> AccessRequest(actions.onRequestAccess)
                state.folder == null -> RootList(state.roots, actions.onOpenRoot)
                else -> FolderList(state, actions)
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
private fun RootList(roots: List<StorageRoot>, onOpenRoot: (StorageRoot) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(roots, key = { it.path }) { root ->
            ListItem(
                headlineContent = {
                    Text(
                        when {
                            !root.removable -> stringResource(Res.string.picker_internal_storage)
                            root.label.isNotBlank() -> root.label
                            else -> stringResource(Res.string.picker_sd_card)
                        },
                    )
                },
                supportingContent = { Text(root.path) },
                leadingContent = {
                    Icon(if (root.removable) Icons.Rounded.SdCard else Icons.Rounded.PhoneAndroid, null)
                },
                trailingContent = { Icon(Icons.Rounded.ChevronRight, null) },
                modifier = Modifier.clickable { onOpenRoot(root) }.testTag(OrganizerTestTags.PICKER_ROW),
            )
        }
    }
}

@Composable
private fun FolderList(state: NewSessionState, actions: NewSessionActions) {
    Column(Modifier.fillMaxSize()) {
        Breadcrumb(state.trail, actions.onOpenTrail)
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
                        EntryRow(entry, state, actions)
                    }
                }
            }
        }
    }
}

/** A spinner that appears only if loading takes a noticeable time, so quick folders do not flash it. */
@Composable
private fun DelayedProgress() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(PROGRESS_DELAY_MILLIS)
        visible = true
    }
    if (visible) CircularProgressIndicator()
}

private const val PROGRESS_DELAY_MILLIS = 150L

@Composable
private fun Breadcrumb(trail: List<String>, onOpenTrail: (Int) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item { TextButton(onClick = { onOpenTrail(-1) }) { Icon(Icons.Rounded.PhoneAndroid, null) } }
        itemsIndexed(trail) { index, name ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { onOpenTrail(index) }) { Text(name, maxLines = 1) }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: FolderEntry, state: NewSessionState, actions: NewSessionActions) {
    val ticked = state.isIncluded(entry.path)
    // Something inside a ticked folder is included already; it cannot be unticked on its own.
    val insideTicked = ticked && !state.isSelected(entry.path)
    ListItem(
        headlineContent = { Text(entry.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = if (entry.isFolder) null else ({ Text(formatSize(entry.sizeBytes)) }),
        leadingContent = {
            Icon(
                when (entry.type) {
                    null -> Icons.Rounded.Folder
                    MediaType.PHOTO -> Icons.Rounded.Image
                    MediaType.VIDEO -> Icons.Rounded.Movie
                },
                contentDescription = null,
                tint = if (entry.isFolder) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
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
private fun SelectionPanel(state: NewSessionState, actions: NewSessionActions) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 12.dp)) {
            if (state.selected.isEmpty()) {
                Text(
                    stringResource(Res.string.picker_nothing_selected),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            } else {
                Text(
                    stringResource(Res.string.picker_selected_count, state.selected.size),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.selected, key = { it.path }) { entry ->
                        InputChip(
                            selected = true,
                            onClick = { actions.onToggle(entry) },
                            label = { Text(entry.name, maxLines = 1) },
                            trailingIcon = {
                                Icon(
                                    Icons.Rounded.Close,
                                    stringResource(Res.string.picker_remove, entry.name),
                                    Modifier.size(18.dp),
                                )
                            },
                        )
                    }
                }
            }
            if (state.foundNothing) {
                Text(
                    stringResource(Res.string.picker_found_nothing),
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
                SortMenu(state.sort, actions.onSort)
            }
            Button(
                onClick = actions.onNext,
                enabled = state.canContinue,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag(OrganizerTestTags.NEXT_BUTTON),
            ) {
                if (state.creating) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.picker_scanning))
                } else {
                    Text(stringResource(Res.string.picker_next))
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

@Composable
private fun SortMenu(current: SortChoice, onSort: (SortChoice) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        AssistChip(
            onClick = { open = true },
            label = { Text(stringResource(current.label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = {
                Icon(
                    Icons.AutoMirrored.Rounded.Sort,
                    stringResource(Res.string.picker_sort),
                    Modifier.size(18.dp)
                )
            },
            modifier = Modifier.testTag(OrganizerTestTags.SORT_BUTTON),
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortChoice.entries.forEach { choice ->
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
