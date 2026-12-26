package org.rafee_m.photo.feature.organizer.review

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.data.FailureReason
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.apply_close
import org.rafee_m.photo.feature.organizer.resources.apply_confirm_body
import org.rafee_m.photo.feature.organizer.resources.apply_confirm_body_delete
import org.rafee_m.photo.feature.organizer.resources.apply_confirm_body_move
import org.rafee_m.photo.feature.organizer.resources.apply_confirm_button
import org.rafee_m.photo.feature.organizer.resources.apply_confirm_button_move
import org.rafee_m.photo.feature.organizer.resources.apply_confirm_title
import org.rafee_m.photo.feature.organizer.resources.apply_done_body
import org.rafee_m.photo.feature.organizer.resources.apply_done_title
import org.rafee_m.photo.feature.organizer.resources.apply_failures
import org.rafee_m.photo.feature.organizer.resources.apply_not_saved
import org.rafee_m.photo.feature.organizer.resources.apply_running
import org.rafee_m.photo.feature.organizer.resources.apply_stop
import org.rafee_m.photo.feature.organizer.resources.apply_stopped_body
import org.rafee_m.photo.feature.organizer.resources.apply_stopped_title
import org.rafee_m.photo.feature.organizer.resources.failure_changed
import org.rafee_m.photo.feature.organizer.resources.failure_copy_mismatch
import org.rafee_m.photo.feature.organizer.resources.failure_missing
import org.rafee_m.photo.feature.organizer.resources.failure_no_space
import org.rafee_m.photo.feature.organizer.resources.failure_no_storage
import org.rafee_m.photo.feature.organizer.resources.failure_no_target_folder
import org.rafee_m.photo.feature.organizer.resources.failure_not_allowed
import org.rafee_m.photo.feature.organizer.resources.failure_unknown_folder
import org.rafee_m.photo.feature.organizer.resources.organizer_cancel
import org.rafee_m.photo.feature.organizer.resources.review_delete
import org.rafee_m.photo.feature.organizer.resources.review_restart_body
import org.rafee_m.photo.feature.organizer.resources.review_restart_confirm
import org.rafee_m.photo.feature.organizer.resources.review_restart_title

/** Asks before anything is deleted or moved: only about what will happen, and that deletion is permanent. */
@Composable
internal fun ConfirmApplyDialog(state: ReviewState, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val deletes = state.deleteCount > 0
    val moves = state.moveCount > 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.apply_confirm_title)) },
        text = {
            Text(
                when {
                    !moves -> stringResource(Res.string.apply_confirm_body_delete, state.deleteCount)
                    !deletes -> stringResource(Res.string.apply_confirm_body_move, state.moveCount)
                    else -> stringResource(Res.string.apply_confirm_body, state.deleteCount, state.moveCount)
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(OrganizerTestTags.CONFIRM_APPLY)) {
                val label = when {
                    !moves -> Res.string.review_delete
                    !deletes -> Res.string.apply_confirm_button_move
                    else -> Res.string.apply_confirm_button
                }
                // Red only when something is deleted for good.
                Text(stringResource(label), color = if (deletes) MaterialTheme.colorScheme.error else Color.Unspecified)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.organizer_cancel)) } },
    )
}

/** While running: progress that cannot be dismissed, only stopped. Afterwards: the result and any failures. */
@Composable
internal fun ApplyProgress(apply: ApplyState, onStop: () -> Unit, onClose: () -> Unit) {
    when (apply) {
        ApplyState.Idle -> Unit
        is ApplyState.Running -> AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = { Text(stringResource(Res.string.apply_running, apply.done, apply.total)) },
            text = {
                LinearProgressIndicator(
                    progress = { if (apply.total == 0) 1f else apply.done.toFloat() / apply.total },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onStop) { Text(stringResource(Res.string.apply_stop)) } },
        )
        is ApplyState.Finished -> AlertDialog(
            onDismissRequest = onClose,
            title = {
                Text(stringResource(if (apply.stopped) Res.string.apply_stopped_title else Res.string.apply_done_title))
            },
            text = { ApplyResult(apply) },
            confirmButton = {
                TextButton(onClick = onClose, modifier = Modifier.testTag(OrganizerTestTags.CLOSE_RESULT)) {
                    Text(stringResource(Res.string.apply_close))
                }
            },
        )
    }
}

/** Lazy: every photo of a card that was taken out can be in the list. */
@Composable
private fun ApplyResult(result: ApplyState.Finished) {
    LazyColumn {
        item {
            Text(
                stringResource(
                    if (result.stopped) Res.string.apply_stopped_body else Res.string.apply_done_body,
                    result.applied,
                ),
            )
        }
        if (result.notSaved) {
            item {
                Text(
                    stringResource(Res.string.apply_not_saved),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
        if (result.failures.isNotEmpty()) {
            item {
                Text(
                    stringResource(Res.string.apply_failures, result.failures.size),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            items(result.failures) { failure ->
                Text(
                    "${failure.item.name}: ${stringResource(failure.reason.label())}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun FailureReason.label(): StringResource = when (this) {
    FailureReason.MISSING -> Res.string.failure_missing
    FailureReason.NOT_ALLOWED -> Res.string.failure_not_allowed
    FailureReason.COPY_MISMATCH -> Res.string.failure_copy_mismatch
    FailureReason.NO_TARGET_FOLDER -> Res.string.failure_no_target_folder
    FailureReason.NO_SPACE -> Res.string.failure_no_space
    FailureReason.NO_STORAGE -> Res.string.failure_no_storage
    FailureReason.CHANGED -> Res.string.failure_changed
    FailureReason.UNKNOWN_FOLDER -> Res.string.failure_unknown_folder
}

/** Asks before every decision of the session is cleared (Restart in the review's top bar). */
@Composable
internal fun ConfirmRestartDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.review_restart_title)) },
        text = { Text(stringResource(Res.string.review_restart_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(OrganizerTestTags.CONFIRM_RESTART)) {
                Text(stringResource(Res.string.review_restart_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.organizer_cancel)) } },
    )
}
