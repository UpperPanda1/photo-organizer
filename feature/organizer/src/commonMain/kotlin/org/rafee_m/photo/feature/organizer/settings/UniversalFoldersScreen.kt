package org.rafee_m.photo.feature.organizer.settings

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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import org.rafee_m.photo.core.designsystem.component.SettingsHeading
import org.rafee_m.photo.core.designsystem.component.SettingsRowSurface
import org.rafee_m.photo.core.designsystem.theme.folderAccent
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.folders.FolderMark
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.organizer_back
import org.rafee_m.photo.feature.organizer.resources.universal_add
import org.rafee_m.photo.feature.organizer.resources.universal_chosen
import org.rafee_m.photo.feature.organizer.resources.universal_empty
import org.rafee_m.photo.feature.organizer.resources.universal_intro
import org.rafee_m.photo.feature.organizer.resources.universal_move_down
import org.rafee_m.photo.feature.organizer.resources.universal_move_up
import org.rafee_m.photo.feature.organizer.resources.universal_others
import org.rafee_m.photo.feature.organizer.resources.universal_remove
import org.rafee_m.photo.feature.organizer.resources.universal_title

/**
 * Settings → Universal folders: which folders every new session gets, and in which order. A star adds a folder (at
 * the end) or removes it; arrows move it. Stateless.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalFoldersScreen(
    state: UniversalFoldersState,
    onBack: () -> Unit,
    onAdd: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onMove: (folderId: Long, by: Int) -> Unit,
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
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
            Text(
                stringResource(Res.string.universal_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
            )
            if (state.universal.isEmpty() && state.others.isEmpty()) {
                Text(
                    stringResource(Res.string.universal_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                )
            }
            if (state.universal.isNotEmpty()) {
                SettingsHeading(stringResource(Res.string.universal_chosen))
                SettingsGroup {
                    state.universal.forEachIndexed { index, folder ->
                        // Keyed, so a moved folder keeps its row (and TalkBack focus) instead of its position.
                        key(folder.id) {
                            val last = index == state.universal.lastIndex
                            UniversalRow(folder, isFirst = index == 0, isLast = last, onRemove, onMove)
                        }
                    }
                }
            }
            if (state.others.isNotEmpty()) {
                SettingsHeading(stringResource(Res.string.universal_others))
                SettingsGroup {
                    state.others.forEach { folder -> key(folder.id) { OtherRow(folder, onAdd) } }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** A universal folder: move up / down (not past either end) and a filled star to stop adding it. */
@Composable
private fun UniversalRow(
    folder: TargetFolder,
    isFirst: Boolean,
    isLast: Boolean,
    onRemove: (Long) -> Unit,
    onMove: (Long, Int) -> Unit,
) {
    FolderRow(folder) {
        Row {
            Arrow(folder, up = true, enabled = !isFirst, onMove)
            Arrow(folder, up = false, enabled = !isLast, onMove)
            IconButton(
                onClick = { onRemove(folder.id) },
                modifier = Modifier.testTag(UniversalFoldersTestTags.remove(folder.id)),
            ) {
                Icon(
                    Icons.Rounded.Star,
                    stringResource(Res.string.universal_remove, folder.name),
                    tint = folderAccent(folder.colorIndex),
                )
            }
        }
    }
}

/** Any other known folder: an outlined star adds it at the end. */
@Composable
private fun OtherRow(folder: TargetFolder, onAdd: (Long) -> Unit) {
    FolderRow(folder) {
        IconButton(
            onClick = { onAdd(folder.id) },
            modifier = Modifier.testTag(UniversalFoldersTestTags.add(folder.id)),
        ) {
            Icon(Icons.Rounded.StarOutline, stringResource(Res.string.universal_add, folder.name))
        }
    }
}

/** One folder: its mark (colour dot or star), name and path, and its actions on the right. */
@Composable
private fun FolderRow(folder: TargetFolder, actions: @Composable () -> Unit) {
    SettingsRowSurface {
        ListItem(
            headlineContent = { Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = { Text(folder.path, maxLines = 1, overflow = TextOverflow.MiddleEllipsis) },
            leadingContent = { FolderMark(folder) },
            trailingContent = actions,
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

@Composable
private fun Arrow(folder: TargetFolder, up: Boolean, enabled: Boolean, onMove: (Long, Int) -> Unit) {
    IconButton(
        onClick = { onMove(folder.id, if (up) -1 else 1) },
        enabled = enabled,
        modifier = Modifier.testTag(
            if (up) UniversalFoldersTestTags.moveUp(folder.id) else UniversalFoldersTestTags.moveDown(folder.id),
        ),
    ) {
        Icon(
            if (up) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            stringResource(if (up) Res.string.universal_move_up else Res.string.universal_move_down, folder.name),
        )
    }
}
