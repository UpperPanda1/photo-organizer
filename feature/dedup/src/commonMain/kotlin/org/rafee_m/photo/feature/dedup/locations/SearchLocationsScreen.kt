package org.rafee_m.photo.feature.dedup.locations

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
import androidx.compose.material.icons.rounded.Folder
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
import org.rafee_m.photo.core.data.FolderProblem
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.component.ColumnReorder
import org.rafee_m.photo.core.designsystem.component.DragHandle
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsRowSurface
import org.rafee_m.photo.core.designsystem.component.SettleReorder
import org.rafee_m.photo.core.designsystem.component.rememberColumnReorder
import org.rafee_m.photo.core.designsystem.component.reorderable
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_back
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_add
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_drag
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_empty
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_intro
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_move_down
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_move_up
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_remove
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_title

/**
 * Settings → Find Duplicates → Predefined search locations: the folders every new scan offers, in their order. Each
 * has a cross to remove it and a handle to drag it; "Add folders" opens the folder picker. Changes are stored at once.
 * A folder in [problems] says that it cannot be searched, and why; it stays until the user removes it.
 * Stateless.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchLocationsScreen(
    locations: List<String>,
    problems: Map<String, FolderProblem>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.dedup_locations_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.dedup_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            Text(
                stringResource(Res.string.dedup_locations_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
            )
            if (locations.isEmpty()) {
                Text(
                    stringResource(Res.string.dedup_locations_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
                )
            } else {
                Spacer(Modifier.height(16.dp))
                LocationGroup(locations, problems, onRemove, onReorder)
            }
            AddFoldersRow(onAdd)
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** "Add folders": opens the folder picker. Shared by the settings page and the new scan's step. */
@Composable
internal fun AddFoldersRow(onAdd: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(Res.string.dedup_locations_add)) },
        leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.padding(horizontal = 16.dp)
            .clickable(onClick = onAdd)
            .testTag(SearchLocationsTestTags.ADD),
    )
}

@Composable
private fun LocationGroup(
    paths: List<String>,
    problems: Map<String, FolderProblem>,
    onRemove: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
) {
    val reorder = rememberColumnReorder<String>()
    SettingsGroup {
        reorder.shown(paths).forEach { path ->
            // Keyed, so a moved folder keeps its row (and TalkBack focus) instead of its position.
            key(path) { if (path in paths) LocationRow(path, problems[path], reorder, paths, onRemove, onReorder) }
        }
    }
    SettleReorder(reorder, paths)
}

/** One folder: its icon, name and path; remove and drag on the right. */
@Composable
private fun LocationRow(
    path: String,
    problem: FolderProblem?,
    reorder: ColumnReorder<String>,
    paths: List<String>,
    onRemove: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
) {
    val name = path.substringAfterLast('/')
    SettingsRowSurface(Modifier.reorderable(reorder, path)) {
        ListItem(
            headlineContent = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = {
                Column {
                    Text(path, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                    problem?.let { LocationProblem(it) }
                }
            },
            leadingContent = { Icon(Icons.Rounded.Folder, null, tint = MaterialTheme.colorScheme.primary) },
            trailingContent = {
                Row {
                    IconButton(
                        onClick = { onRemove(path) },
                        modifier = Modifier.testTag(SearchLocationsTestTags.remove(path)),
                    ) { Icon(Icons.Rounded.Close, stringResource(Res.string.dedup_locations_remove, name)) }
                    DragHandle(
                        reorder = reorder,
                        key = path,
                        keys = paths,
                        label = stringResource(Res.string.dedup_locations_drag, name),
                        moveUp = stringResource(Res.string.dedup_locations_move_up, name),
                        moveDown = stringResource(Res.string.dedup_locations_move_down, name),
                        onReorder = onReorder,
                        modifier = Modifier.testTag(SearchLocationsTestTags.handle(path)),
                    )
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
