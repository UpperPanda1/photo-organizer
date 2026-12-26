package org.rafee_m.photo.feature.dedup.sessions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.data.DedupSessionInfo
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.theme.mirroredShape
import org.rafee_m.photo.core.media.formatSize
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_back
import org.rafee_m.photo.feature.dedup.resources.dedup_cancel
import org.rafee_m.photo.feature.dedup.resources.dedup_delete_session
import org.rafee_m.photo.feature.dedup.resources.dedup_delete_session_body
import org.rafee_m.photo.feature.dedup.resources.dedup_delete_session_title
import org.rafee_m.photo.feature.dedup.resources.dedup_empty_body
import org.rafee_m.photo.feature.dedup.resources.dedup_empty_title
import org.rafee_m.photo.feature.dedup.resources.dedup_more_sources
import org.rafee_m.photo.feature.dedup.resources.dedup_name
import org.rafee_m.photo.feature.dedup.resources.dedup_new_scan
import org.rafee_m.photo.feature.dedup.resources.dedup_not_scanned
import org.rafee_m.photo.feature.dedup.resources.dedup_rename
import org.rafee_m.photo.feature.dedup.resources.dedup_save
import org.rafee_m.photo.feature.dedup.resources.dedup_session_menu
import org.rafee_m.photo.feature.dedup.resources.dedup_session_none
import org.rafee_m.photo.feature.dedup.resources.dedup_sets
import org.rafee_m.photo.feature.dedup.resources.dedup_sets_up_to
import org.rafee_m.photo.feature.dedup.resources.dedup_settings
import org.rafee_m.photo.feature.dedup.resources.dedup_title

/** Room for the floating button below the last card. */
private val FabClearance = 96.dp

private val SessionCardShape = mirroredShape(large = 28.dp, small = 8.dp)

/**
 * Find Duplicates' sessions, like the organizer's: each card names what was picked and what its last scan found;
 * rename and delete in its menu (deleting forgets the choices, never a photo).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DedupSessionsScreen(
    sessions: List<DedupSessionInfo>?,
    onBack: () -> Unit,
    onNewScan: () -> Unit,
    onOpenSession: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var renaming by remember { mutableStateOf<DedupSessionInfo?>(null) }
    var deleting by remember { mutableStateOf<DedupSessionInfo?>(null) }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.dedup_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.dedup_back))
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag(DedupTestTags.SESSIONS_SETTINGS)) {
                        Icon(Icons.Rounded.Settings, stringResource(Res.string.dedup_settings))
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewScan,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.dedup_new_scan)) },
                modifier = Modifier.testTag(DedupTestTags.NEW_SCAN),
            )
        },
    ) { padding ->
        when {
            sessions == null -> Unit
            sessions.isEmpty() -> EmptySessions(Modifier.padding(padding))
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = FabClearance),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                items(sessions, key = { it.id }) { session ->
                    SessionCard(
                        session = session,
                        onOpen = { onOpenSession(session.id) },
                        onRename = { renaming = session },
                        onDelete = { deleting = session },
                    )
                }
            }
        }
    }
    renaming?.let { session ->
        RenameDialog(session.name, onDismiss = { renaming = null }) { name ->
            onRename(session.id, name)
            renaming = null
        }
    }
    deleting?.let { session ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(Res.string.dedup_delete_session_title)) },
            text = { Text(stringResource(Res.string.dedup_delete_session_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(session.id)
                    deleting = null
                }) { Text(stringResource(Res.string.dedup_delete_session)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.dedup_cancel)) }
            },
        )
    }
}

@Composable
private fun EmptySessions(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Rounded.ContentCopy,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(Res.string.dedup_empty_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.dedup_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SessionCard(session: DedupSessionInfo, onOpen: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    Card(
        onClick = onOpen,
        shape = SessionCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth().testTag(DedupTestTags.SESSION_CARD),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        session.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        sourceSummary(session.sources),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SessionMenu(onRename, onDelete)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    session.scannedAt == null -> stringResource(Res.string.dedup_not_scanned)
                    session.setCount == 0 -> stringResource(Res.string.dedup_session_none)
                    else -> stringResource(
                        Res.string.dedup_sets_up_to,
                        pluralStringResource(Res.plurals.dedup_sets, session.setCount, session.setCount),
                        formatSize(session.freeableBytes),
                    )
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SessionMenu(onRename: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.testTag(DedupTestTags.SESSION_MENU)) {
            Icon(Icons.Rounded.MoreVert, stringResource(Res.string.dedup_session_menu))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(Res.string.dedup_rename)) }, onClick = {
                open = false
                onRename()
            })
            DropdownMenuItem(text = { Text(stringResource(Res.string.dedup_delete_session)) }, onClick = {
                open = false
                onDelete()
            })
        }
    }
}

@Composable
private fun RenameDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.dedup_rename)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(Res.string.dedup_name)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(Res.string.dedup_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.dedup_cancel)) } },
    )
}

/** "DCIM/Camera" for one source; "DCIM/Camera +2 more" for several (as the organizer's list says it). */
@Composable
private fun sourceSummary(sources: List<String>): String {
    val first = sources.firstOrNull()?.trimEnd('/')?.split('/')?.takeLast(2)?.joinToString("/") ?: return ""
    return if (sources.size == 1) first else stringResource(Res.string.dedup_more_sources, first, sources.size - 1)
}
