package org.rafee_m.photo.feature.organizer.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.theme.folderAccent
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.picker_add_folder
import org.rafee_m.photo.feature.organizer.resources.picker_back
import org.rafee_m.photo.feature.organizer.resources.picker_folders_hint
import org.rafee_m.photo.feature.organizer.resources.picker_folders_none
import org.rafee_m.photo.feature.organizer.resources.picker_folders_title
import org.rafee_m.photo.feature.organizer.resources.picker_skip
import org.rafee_m.photo.feature.organizer.resources.picker_skip_without_universal
import org.rafee_m.photo.feature.organizer.resources.picker_start
import org.rafee_m.photo.feature.organizer.resources.picker_start_without_universal
import org.rafee_m.photo.feature.organizer.resources.picker_universal

/**
 * The second step of starting a session: tick the folders photos can be moved into (every folder used before is
 * listed; universal ones carry a star), or add one. With nothing ticked the buttons skip; "w/o universal" leaves the
 * universal folders out of this session.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FolderStep(state: NewSessionState, actions: NewSessionActions, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.picker_folders_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onUp) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.picker_back))
                    }
                },
            )
        },
        bottomBar = { StartButtons(state, actions.onStart) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                val hint = if (state.knownFolders.isEmpty()) {
                    Res.string.picker_folders_none
                } else {
                    Res.string.picker_folders_hint
                }
                Text(
                    stringResource(hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            items(state.knownFolders, key = { it.id }) { folder ->
                FolderRow(folder, chosen = folder.id in state.chosenFolders, onToggle = actions.onToggleFolder)
            }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.picker_add_folder)) },
                    leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = actions.onAddFolder)
                        .testTag(OrganizerTestTags.PICKER_ADD_FOLDER),
                )
            }
        }
    }
}

@Composable
private fun FolderRow(folder: TargetFolder, chosen: Boolean, onToggle: (Long) -> Unit) {
    ListItem(
        headlineContent = { Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Text(
                if (folder.universal) stringResource(Res.string.picker_universal) else folder.path,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingContent = { FolderMark(folder) },
        trailingContent = { Checkbox(checked = chosen, onCheckedChange = { onToggle(folder.id) }) },
        modifier = Modifier.clickable { onToggle(folder.id) },
    )
}

/** A folder's colour as a dot, or as a star for a universal folder. */
@Composable
internal fun FolderMark(folder: TargetFolder, modifier: Modifier = Modifier) {
    val accent = folderAccent(folder.colorIndex)
    if (folder.universal) {
        Icon(
            Icons.Rounded.Star,
            contentDescription = null,
            tint = accent,
            modifier = modifier.size(16.dp).testTag(OrganizerTestTags.universalStar(folder.id)),
        )
    } else {
        Box(modifier.size(16.dp), contentAlignment = Alignment.Center) {
            Surface(shape = CircleShape, color = accent, modifier = Modifier.size(10.dp)) {}
        }
    }
}

/** "Skip" / "Start" and their "w/o universal" variants, side by side. */
@Composable
private fun StartButtons(state: NewSessionState, onStart: (Boolean) -> Unit) {
    val none = state.chosenFolders.isEmpty()
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            OutlinedButton(
                onClick = { onStart(false) },
                enabled = !state.creating,
                modifier = Modifier.weight(1f).testTag(OrganizerTestTags.START_WITHOUT_UNIVERSAL),
            ) {
                val label = if (none) {
                    Res.string.picker_skip_without_universal
                } else {
                    Res.string.picker_start_without_universal
                }
                Text(stringResource(label), textAlign = TextAlign.Center)
            }
            Button(
                onClick = { onStart(true) },
                enabled = !state.creating,
                modifier = Modifier.weight(1f).testTag(OrganizerTestTags.START_BUTTON),
            ) {
                Text(stringResource(if (none) Res.string.picker_skip else Res.string.picker_start))
            }
        }
    }
}
