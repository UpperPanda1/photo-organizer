package org.rafee_m.photo.feature.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.data.RenameFailure
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.batch_close
import org.rafee_m.photo.feature.batch.resources.batch_continue
import org.rafee_m.photo.feature.batch.resources.batch_undo
import org.rafee_m.photo.feature.batch.resources.failure_changed
import org.rafee_m.photo.feature.batch.resources.failure_missing
import org.rafee_m.photo.feature.batch.resources.failure_name_taken
import org.rafee_m.photo.feature.batch.resources.failure_no_storage
import org.rafee_m.photo.feature.batch.resources.failure_not_allowed
import org.rafee_m.photo.feature.batch.resources.run_done
import org.rafee_m.photo.feature.batch.resources.run_later
import org.rafee_m.photo.feature.batch.resources.run_not_started_body
import org.rafee_m.photo.feature.batch.resources.run_not_started_title
import org.rafee_m.photo.feature.batch.resources.run_not_undone_body
import org.rafee_m.photo.feature.batch.resources.run_not_undone_title
import org.rafee_m.photo.feature.batch.resources.run_renamed
import org.rafee_m.photo.feature.batch.resources.run_renaming
import org.rafee_m.photo.feature.batch.resources.run_stop
import org.rafee_m.photo.feature.batch.resources.run_stopped_at
import org.rafee_m.photo.feature.batch.resources.run_stopped_earlier
import org.rafee_m.photo.feature.batch.resources.run_stopped_for_good
import org.rafee_m.photo.feature.batch.resources.run_stopped_not_saved
import org.rafee_m.photo.feature.batch.resources.run_stopped_rename
import org.rafee_m.photo.feature.batch.resources.run_stopped_title
import org.rafee_m.photo.feature.batch.resources.run_stopped_undo
import org.rafee_m.photo.feature.batch.resources.run_undoing
import org.rafee_m.photo.feature.batch.resources.run_undone_body
import org.rafee_m.photo.feature.batch.resources.run_undone_left
import org.rafee_m.photo.feature.batch.resources.run_undone_title

/** While running: progress that can only be stopped. Afterwards: the result, with Undo, or what can be done now. */
@Composable
fun RenameRunDialog(run: RenameRun, actions: RunActions) {
    when (run) {
        RenameRun.Idle, RenameRun.Outdated -> Unit
        is RenameRun.Running -> AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = {
                val title = if (run.undoing) Res.string.run_undoing else Res.string.run_renaming
                Text(stringResource(title, (run.fraction * PERCENT).toInt()))
            },
            text = { LinearProgressIndicator(progress = { run.fraction }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {},
            dismissButton = { DialogButton(Res.string.run_stop, BatchTestTags.RUN_STOP, actions.onStop) },
        )
        is RenameRun.Renamed -> ResultDialog(
            title = stringResource(Res.string.run_done),
            onClose = actions.onClose,
            other = { DialogButton(Res.string.batch_undo, BatchTestTags.RUN_UNDO, actions.onUndo) },
        ) { Text(pluralStringResource(Res.plurals.run_renamed, run.files, run.files)) }
        is RenameRun.Undone -> ResultDialog(stringResource(Res.string.run_undone_title), actions.onClose) {
            Undone(run.left)
        }
        is RenameRun.NotUndone -> ResultDialog(stringResource(Res.string.run_not_undone_title), actions.onClose) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Cause(run.cause)
                Text(stringResource(Res.string.run_not_undone_body))
            }
        }
        is RenameRun.Stopped -> StoppedDialog(run, actions)
        is RenameRun.NotStarted -> ResultDialog(stringResource(Res.string.run_not_started_title), actions.onClose) {
            if (run.cause == StopCause.NotSaved) {
                Text(stringResource(Res.string.run_not_started_body))
            } else {
                Cause(run.cause)
            }
        }
    }
}

@Composable
private fun ResultDialog(
    title: String,
    onClose: () -> Unit,
    other: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = content,
        confirmButton = { DialogButton(Res.string.batch_close, BatchTestTags.RUN_CLOSE, onClose) },
        dismissButton = other,
    )
}

/** Lazy: every photo of a batch can be in the list. */
@Composable
private fun Undone(left: List<String>) {
    LazyColumn {
        if (left.isEmpty()) {
            item { Text(stringResource(Res.string.run_undone_body)) }
        } else {
            item { Text(pluralStringResource(Res.plurals.run_undone_left, left.size, left.size)) }
            items(left) { path ->
                Text(
                    path.substringAfterLast('/'),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StoppedDialog(run: RenameRun.Stopped, actions: RunActions) {
    AlertDialog(
        onDismissRequest = actions.onClose,
        title = { Text(stringResource(Res.string.run_stopped_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Cause(run.cause)
                val rest = when {
                    run.undoing -> Res.string.run_stopped_undo
                    run.canContinue -> Res.string.run_stopped_rename
                    else -> Res.string.run_stopped_for_good
                }
                Text(stringResource(rest))
            }
        },
        confirmButton = {
            if (run.canContinue) {
                DialogButton(Res.string.batch_continue, BatchTestTags.RUN_CONTINUE, actions.onContinue)
            } else {
                DialogButton(Res.string.batch_undo, BatchTestTags.RUN_UNDO, actions.onUndo)
            }
        },
        dismissButton = {
            DialogButton(Res.string.run_later, BatchTestTags.RUN_CLOSE, actions.onClose)
            if (!run.undoing && run.canContinue) {
                DialogButton(Res.string.batch_undo, BatchTestTags.RUN_UNDO, actions.onUndo)
            }
        },
    )
}

/** Why it stopped; nothing when the user did it. */
@Composable
private fun Cause(cause: StopCause) = when (cause) {
    StopCause.User -> Unit
    is StopCause.AtFile -> Text(
        stringResource(
            Res.string.run_stopped_at,
            cause.path.substringAfterLast('/'),
            stringResource(cause.reason.label()),
        ),
        color = MaterialTheme.colorScheme.error,
    )
    StopCause.NotSaved -> Text(
        stringResource(Res.string.run_stopped_not_saved),
        color = MaterialTheme.colorScheme.error,
    )
    StopCause.Earlier -> Text(stringResource(Res.string.run_stopped_earlier))
}

@Composable
private fun DialogButton(label: StringResource, tag: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.testTag(tag)) { Text(stringResource(label)) }
}

private fun RenameFailure.label(): StringResource = when (this) {
    RenameFailure.MISSING -> Res.string.failure_missing
    RenameFailure.CHANGED -> Res.string.failure_changed
    RenameFailure.NAME_TAKEN -> Res.string.failure_name_taken
    RenameFailure.NOT_ALLOWED -> Res.string.failure_not_allowed
    RenameFailure.NO_STORAGE -> Res.string.failure_no_storage
}

private const val PERCENT = 100
