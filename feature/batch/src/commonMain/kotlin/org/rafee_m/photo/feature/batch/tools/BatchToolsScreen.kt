package org.rafee_m.photo.feature.batch.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.data.RenameRecord
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsLink
import org.rafee_m.photo.core.designsystem.theme.mirroredShape
import org.rafee_m.photo.core.media.formatDate
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.batch_back
import org.rafee_m.photo.feature.batch.resources.batch_cancel
import org.rafee_m.photo.feature.batch.resources.batch_clean
import org.rafee_m.photo.feature.batch.resources.batch_clean_summary
import org.rafee_m.photo.feature.batch.resources.batch_continue
import org.rafee_m.photo.feature.batch.resources.batch_files
import org.rafee_m.photo.feature.batch.resources.batch_last_rename
import org.rafee_m.photo.feature.batch.resources.batch_last_summary
import org.rafee_m.photo.feature.batch.resources.batch_leave
import org.rafee_m.photo.feature.batch.resources.batch_leave_body
import org.rafee_m.photo.feature.batch.resources.batch_leave_title
import org.rafee_m.photo.feature.batch.resources.batch_rename
import org.rafee_m.photo.feature.batch.resources.batch_rename_note
import org.rafee_m.photo.feature.batch.resources.batch_rename_note_favourites
import org.rafee_m.photo.feature.batch.resources.batch_rename_note_others
import org.rafee_m.photo.feature.batch.resources.batch_rename_summary
import org.rafee_m.photo.feature.batch.resources.batch_tags
import org.rafee_m.photo.feature.batch.resources.batch_tags_summary
import org.rafee_m.photo.feature.batch.resources.batch_title
import org.rafee_m.photo.feature.batch.resources.batch_undo
import org.rafee_m.photo.feature.batch.resources.batch_undo_body
import org.rafee_m.photo.feature.batch.resources.batch_undo_half_done_body
import org.rafee_m.photo.feature.batch.resources.batch_undo_title
import org.rafee_m.photo.feature.batch.resources.batch_unfinished_body
import org.rafee_m.photo.feature.batch.resources.batch_unfinished_title
import org.rafee_m.photo.feature.batch.resources.batch_unfinished_undo_body
import org.rafee_m.photo.feature.batch.resources.batch_unfinished_undo_title

private val CardShape = mirroredShape(large = 28.dp, small = 8.dp)

@Suppress("LongParameterList") // One callback per user action.
class BatchToolsActions(
    val onBack: () -> Unit,
    val onRename: () -> Unit,
    val onClean: () -> Unit,
    val onTags: () -> Unit,
    val onContinue: () -> Unit,
    val onUndo: () -> Unit,
    val onLeave: () -> Unit,
)

/**
 * The tools that change many photos at once, and the [last] rename: undone from here at any time, and finished first
 * when it was cut off, or left as it is when it cannot be. Stateless.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchToolsScreen(
    last: RenameRecord?,
    losesFavourites: Boolean,
    actions: BatchToolsActions,
    modifier: Modifier = Modifier,
) {
    var askUndo by rememberSaveable { mutableStateOf(false) }
    var askLeave by rememberSaveable { mutableStateOf(false) }
    val halfDone = last != null && !last.isFinished
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.batch_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.batch_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)
                .padding(vertical = 8.dp),
        ) {
            if (last != null && halfDone) {
                HalfDoneCard(
                    last,
                    onContinue = actions.onContinue,
                    onUndo = { askUndo = true },
                    onLeave = { askLeave = true },
                )
            }
            SettingsGroup {
                SettingsLink(
                    title = stringResource(Res.string.batch_rename),
                    summary = stringResource(Res.string.batch_rename_summary),
                    icon = Icons.Rounded.DriveFileRenameOutline,
                    enabled = !halfDone,
                    onClick = actions.onRename,
                    modifier = Modifier.testTag(BatchTestTags.RENAME_TOOL),
                )
                SettingsLink(
                    title = stringResource(Res.string.batch_clean),
                    summary = stringResource(Res.string.batch_clean_summary),
                    icon = Icons.Rounded.LocationOff,
                    // Going on with a rename finds its photos by their size, which cleaning changes.
                    enabled = !halfDone,
                    onClick = actions.onClean,
                    modifier = Modifier.testTag(BatchTestTags.CLEAN_TOOL),
                )
                SettingsLink(
                    title = stringResource(Res.string.batch_tags),
                    summary = stringResource(Res.string.batch_tags_summary),
                    icon = Icons.Rounded.Sell,
                    // As above: tags change the size too.
                    enabled = !halfDone,
                    onClick = actions.onTags,
                    modifier = Modifier.testTag(BatchTestTags.TAGS_TOOL),
                )
            }
            if (last != null && !halfDone) LastRenameCard(last, onUndo = { askUndo = true })
            Notes(losesFavourites)
        }
    }
    if (askUndo && last != null) {
        Question(
            title = Res.string.batch_undo_title,
            body = if (halfDone) {
                stringResource(Res.string.batch_undo_half_done_body)
            } else {
                pluralStringResource(Res.plurals.batch_undo_body, last.photos, last.photos)
            },
            yes = Res.string.batch_undo,
            yesTag = BatchTestTags.CONFIRM_UNDO,
            onYes = actions.onUndo,
            onClose = { askUndo = false },
        )
    }
    if (askLeave && halfDone) {
        Question(
            title = Res.string.batch_leave_title,
            body = stringResource(Res.string.batch_leave_body),
            yes = Res.string.batch_leave,
            yesTag = BatchTestTags.CONFIRM_LEAVE,
            onYes = actions.onLeave,
            onClose = { askLeave = false },
        )
    }
}

@Composable
@Suppress("LongParameterList") // the dialog's texts and what its buttons do
private fun Question(
    title: StringResource,
    body: String,
    yes: StringResource,
    yesTag: String,
    onYes: () -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(title)) },
        text = { Text(body) },
        confirmButton = {
            TextButton(
                onClick = {
                    onClose()
                    onYes()
                },
                modifier = Modifier.testTag(yesTag),
            ) { Text(stringResource(yes)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.batch_cancel)) } },
    )
}

@Composable
private fun HalfDoneCard(
    last: RenameRecord,
    onContinue: () -> Unit,
    onUndo: () -> Unit,
    onLeave: () -> Unit,
) {
    val (title, body) = if (last.undoing) {
        Res.string.batch_unfinished_undo_title to Res.string.batch_unfinished_undo_body
    } else {
        Res.string.batch_unfinished_title to Res.string.batch_unfinished_body
    }
    LastCard(
        title = stringResource(title),
        body = stringResource(body),
        container = MaterialTheme.colorScheme.tertiaryContainer,
        content = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        CardButton(Res.string.batch_leave, BatchTestTags.LAST_LEAVE, onLeave)
        if (!last.undoing) CardButton(Res.string.batch_undo, BatchTestTags.LAST_UNDO, onUndo)
        Button(onClick = onContinue, modifier = Modifier.testTag(BatchTestTags.LAST_CONTINUE)) {
            Text(stringResource(Res.string.batch_continue))
        }
    }
}

@Composable
private fun LastRenameCard(last: RenameRecord, onUndo: () -> Unit) {
    val files = pluralStringResource(Res.plurals.batch_files, last.photos, last.photos)
    LastCard(
        title = stringResource(Res.string.batch_last_rename),
        body = stringResource(Res.string.batch_last_summary, files, formatDate(last.startedAt)),
        container = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = MaterialTheme.colorScheme.onSurface,
    ) { CardButton(Res.string.batch_undo, BatchTestTags.LAST_UNDO, onUndo) }
}

@Composable
private fun LastCard(
    title: String,
    body: String,
    container: Color,
    content: Color,
    buttons: @Composable () -> Unit,
) {
    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            // Wraps: three buttons do not fit side by side on a small phone with large text.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { buttons() }
        }
    }
}

@Composable
private fun CardButton(label: StringResource, tag: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.testTag(tag)) { Text(stringResource(label)) }
}

/** What renaming does beyond the names, said before it is used. */
@Composable
private fun Notes(losesFavourites: Boolean) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 32.dp),
    ) {
        Note(Res.string.batch_rename_note)
        Note(Res.string.batch_rename_note_others)
        if (losesFavourites) Note(Res.string.batch_rename_note_favourites)
    }
}

@Composable
private fun Note(text: StringResource) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
