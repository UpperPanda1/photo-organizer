package org.rafee_m.photo.feature.organizer.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsRowSurface
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.folders.ColumnReorder
import org.rafee_m.photo.feature.organizer.folders.DragHandle
import org.rafee_m.photo.feature.organizer.folders.FolderMark
import org.rafee_m.photo.feature.organizer.folders.SettleReorder
import org.rafee_m.photo.feature.organizer.folders.rememberColumnReorder
import org.rafee_m.photo.feature.organizer.folders.reorderable
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.organizer_back
import org.rafee_m.photo.feature.organizer.resources.picker_add_folder
import org.rafee_m.photo.feature.organizer.resources.universal_drag
import org.rafee_m.photo.feature.organizer.resources.universal_empty
import org.rafee_m.photo.feature.organizer.resources.universal_intro
import org.rafee_m.photo.feature.organizer.resources.universal_move_down
import org.rafee_m.photo.feature.organizer.resources.universal_move_up
import org.rafee_m.photo.feature.organizer.resources.universal_remove
import org.rafee_m.photo.feature.organizer.resources.universal_title

/**
 * Settings → Universal folders: the folders every new session offers, in their order. Each has a cross to remove it
 * and a handle to drag it; "Add folders" opens the folder picker. Changes are stored at once. Stateless.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalFoldersScreen(
    folders: List<TargetFolder>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (Long) -> Unit,
    onReorder: (List<Long>) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.universal_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.organizer_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            Text(
                stringResource(Res.string.universal_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
            )
            if (folders.isEmpty()) {
                Text(
                    stringResource(Res.string.universal_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
                )
            } else {
                Spacer(Modifier.height(16.dp))
                UniversalGroup(folders, onRemove, onReorder)
            }
            ListItem(
                headlineContent = { Text(stringResource(Res.string.picker_add_folder)) },
                leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.padding(horizontal = 16.dp)
                    .clickable(onClick = onAdd)
                    .testTag(UniversalFoldersTestTags.ADD),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun UniversalGroup(folders: List<TargetFolder>, onRemove: (Long) -> Unit, onReorder: (List<Long>) -> Unit) {
    val reorder = rememberColumnReorder<Long>()
    val keys = folders.map { it.id }
    val byId = folders.associateBy { it.id }
    SettingsGroup {
        reorder.shown(keys).forEach { id ->
            // Keyed, so a moved folder keeps its row (and TalkBack focus) instead of its position.
            key(id) { byId[id]?.let { UniversalRow(it, reorder, keys, onRemove, onReorder) } }
        }
    }
    SettleReorder(reorder, keys)
}

/** One folder: its mark (a star in its colour), name and path; remove and drag on the right. */
@Composable
private fun UniversalRow(
    folder: TargetFolder,
    reorder: ColumnReorder<Long>,
    keys: List<Long>,
    onRemove: (Long) -> Unit,
    onReorder: (List<Long>) -> Unit,
) {
    SettingsRowSurface(Modifier.reorderable(reorder, folder.id)) {
        ListItem(
            headlineContent = { Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = { Text(folder.path, maxLines = 1, overflow = TextOverflow.MiddleEllipsis) },
            leadingContent = { FolderMark(folder) },
            trailingContent = {
                Row {
                    IconButton(
                        onClick = { onRemove(folder.id) },
                        modifier = Modifier.testTag(UniversalFoldersTestTags.remove(folder.id)),
                    ) { Icon(Icons.Rounded.Close, stringResource(Res.string.universal_remove, folder.name)) }
                    DragHandle(
                        reorder = reorder,
                        key = folder.id,
                        keys = keys,
                        description = stringResource(Res.string.universal_drag, folder.name),
                        moveUp = stringResource(Res.string.universal_move_up, folder.name),
                        moveDown = stringResource(Res.string.universal_move_down, folder.name),
                        onReorder = onReorder,
                        modifier = Modifier.testTag(UniversalFoldersTestTags.handle(folder.id)),
                    )
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
