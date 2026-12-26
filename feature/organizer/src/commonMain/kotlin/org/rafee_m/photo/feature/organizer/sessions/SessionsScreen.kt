package org.rafee_m.photo.feature.organizer.sessions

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
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.material3.LinearProgressIndicator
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
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.theme.mirroredShape
import org.rafee_m.photo.core.session.SessionInfo
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.organizer_back
import org.rafee_m.photo.feature.organizer.resources.organizer_cancel
import org.rafee_m.photo.feature.organizer.resources.organizer_delete
import org.rafee_m.photo.feature.organizer.resources.organizer_delete_body
import org.rafee_m.photo.feature.organizer.resources.organizer_delete_title
import org.rafee_m.photo.feature.organizer.resources.organizer_done
import org.rafee_m.photo.feature.organizer.resources.organizer_empty_body
import org.rafee_m.photo.feature.organizer.resources.organizer_empty_title
import org.rafee_m.photo.feature.organizer.resources.organizer_more_sources
import org.rafee_m.photo.feature.organizer.resources.organizer_name
import org.rafee_m.photo.feature.organizer.resources.organizer_new_session
import org.rafee_m.photo.feature.organizer.resources.organizer_progress
import org.rafee_m.photo.feature.organizer.resources.organizer_rename
import org.rafee_m.photo.feature.organizer.resources.organizer_save
import org.rafee_m.photo.feature.organizer.resources.organizer_session_menu
import org.rafee_m.photo.feature.organizer.resources.organizer_settings
import org.rafee_m.photo.feature.organizer.resources.organizer_title

/** The app's signature shape (as on the home cards), at the size of a list card. */
private val SessionCardShape = mirroredShape(large = 28.dp, small = 8.dp)

/**
 * The organizer's start screen: saved sessions, most recently used first, and a button for a new one.
 * Stateless. [sessions] is null while loading.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionsScreen(
    sessions: List<SessionInfo>?,
    onBack: () -> Unit,
    onNewSession: () -> Unit,
    onOpenSession: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var renaming by remember { mutableStateOf<SessionInfo?>(null) }
    var deleting by remember { mutableStateOf<SessionInfo?>(null) }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.organizer_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.organizer_back))
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag(OrganizerTestTags.SESSIONS_SETTINGS),
                    ) {
                        Icon(Icons.Rounded.Settings, stringResource(Res.string.organizer_settings))
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewSession,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.organizer_new_session)) },
                modifier = Modifier.testTag(OrganizerTestTags.NEW_SESSION_BUTTON),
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
        RenameDialog(session.setup.name, onDismiss = { renaming = null }) { name ->
            onRename(session.id, name)
            renaming = null
        }
    }
    deleting?.let { session ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(Res.string.organizer_delete_title)) },
            text = { Text(stringResource(Res.string.organizer_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(session.id)
                    deleting = null
                }) { Text(stringResource(Res.string.organizer_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.organizer_cancel)) }
            },
        )
    }
}

/** Room for the floating button below the last card. */
private val FabClearance = 96.dp

@Composable
private fun EmptySessions(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Rounded.PhotoLibrary,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(Res.string.organizer_empty_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.organizer_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SessionCard(session: SessionInfo, onOpen: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    val done = session.total - session.undecided
    Card(
        onClick = onOpen,
        shape = SessionCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth().testTag(OrganizerTestTags.SESSION_CARD),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        session.setup.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        sourceSummary(session.setup.sources),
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
                if (session.undecided == 0) {
                    stringResource(Res.string.organizer_done, session.total)
                } else {
                    stringResource(Res.string.organizer_progress, session.undecided, session.total)
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (session.total == 0) 1f else done.toFloat() / session.total },
                modifier = Modifier.fillMaxWidth().padding(end = 12.dp),
            )
        }
    }
}

@Composable
private fun SessionMenu(onRename: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.testTag(OrganizerTestTags.SESSION_MENU)) {
            Icon(Icons.Rounded.MoreVert, stringResource(Res.string.organizer_session_menu))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(Res.string.organizer_rename)) }, onClick = {
                open = false
                onRename()
            })
            DropdownMenuItem(text = { Text(stringResource(Res.string.organizer_delete)) }, onClick = {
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
        title = { Text(stringResource(Res.string.organizer_rename)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(Res.string.organizer_name)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(Res.string.organizer_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.organizer_cancel)) } },
    )
}

/** "DCIM/Camera" for one source (the name usually is its last part already); "DCIM/Camera +2 more" for several. */
@Composable
private fun sourceSummary(sources: List<String>): String {
    val first = sources.firstOrNull()?.trimEnd('/')?.split('/')?.takeLast(2)?.joinToString("/") ?: return ""
    return if (sources.size == 1) first else stringResource(Res.string.organizer_more_sources, first, sources.size - 1)
}
