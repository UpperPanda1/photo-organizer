package org.rafee_m.photo.feature.dedup.results

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.media.formatSize
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_cancel
import org.rafee_m.photo.feature.dedup.resources.dedup_close
import org.rafee_m.photo.feature.dedup.resources.dedup_confirm_frees
import org.rafee_m.photo.feature.dedup.resources.dedup_confirm_kind
import org.rafee_m.photo.feature.dedup.resources.dedup_confirm_not_identical
import org.rafee_m.photo.feature.dedup.resources.dedup_confirm_permanent
import org.rafee_m.photo.feature.dedup.resources.dedup_confirm_title
import org.rafee_m.photo.feature.dedup.resources.dedup_delete
import org.rafee_m.photo.feature.dedup.resources.dedup_delete_stopped_title
import org.rafee_m.photo.feature.dedup.resources.dedup_deleted_body
import org.rafee_m.photo.feature.dedup.resources.dedup_deleted_title
import org.rafee_m.photo.feature.dedup.resources.dedup_deleting
import org.rafee_m.photo.feature.dedup.resources.dedup_not_deleted
import org.rafee_m.photo.feature.dedup.resources.dedup_reason_changed
import org.rafee_m.photo.feature.dedup.resources.dedup_reason_keeper_changed
import org.rafee_m.photo.feature.dedup.resources.dedup_reason_refused
import org.rafee_m.photo.feature.dedup.resources.dedup_retry
import org.rafee_m.photo.feature.dedup.resources.dedup_stop

/** The dialog of each step that has one; the wait with Undo is in the results' bottom bar. */
@Composable
internal fun DeleteDialogs(delete: DeleteState, actions: DeleteActions) {
    when (delete) {
        is DeleteState.Confirm -> ConfirmDeleteDialog(delete.plan, actions)
        is DeleteState.Running -> AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = { Text(stringResource(Res.string.dedup_deleting, delete.done, delete.total)) },
            text = {
                LinearProgressIndicator(
                    progress = { if (delete.total == 0) 1f else delete.done.toFloat() / delete.total },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = actions.onStop, modifier = Modifier.testTag(DedupTestTags.DELETE_STOP)) {
                    Text(stringResource(Res.string.dedup_stop))
                }
            },
        )
        is DeleteState.Finished -> DeleteResultDialog(delete, actions)
        DeleteState.Idle, is DeleteState.Waiting -> Unit
    }
}

/** Counts per kind, the space freed, that similar photos are not identical, and that deleting is permanent. */
@Composable
private fun ConfirmDeleteDialog(plan: DeletePlan, actions: DeleteActions) {
    AlertDialog(
        onDismissRequest = actions.onCancel,
        title = { Text(pluralStringResource(Res.plurals.dedup_confirm_title, plan.count, plan.count)) },
        text = {
            Column {
                SetKind.entries.forEach { kind ->
                    val count = plan.perKind[kind] ?: return@forEach
                    Text(stringResource(Res.string.dedup_confirm_kind, stringResource(kind.title), count))
                }
                Text(stringResource(Res.string.dedup_confirm_frees, formatSize(plan.bytes)))
                Spacer(Modifier.size(12.dp))
                if (plan.perKind.keys.any { it != SetKind.EXACT }) {
                    Text(stringResource(Res.string.dedup_confirm_not_identical))
                    Spacer(Modifier.size(8.dp))
                }
                Text(stringResource(Res.string.dedup_confirm_permanent), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = actions.onConfirm, modifier = Modifier.testTag(DedupTestTags.CONFIRM_DELETE)) {
                Text(stringResource(Res.string.dedup_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = actions.onCancel) { Text(stringResource(Res.string.dedup_cancel)) } },
    )
}

@Composable
private fun DeleteResultDialog(result: DeleteState.Finished, actions: DeleteActions) {
    AlertDialog(
        onDismissRequest = actions.onClose,
        title = {
            Text(
                stringResource(
                    if (result.stopped) Res.string.dedup_delete_stopped_title else Res.string.dedup_deleted_title,
                ),
            )
        },
        text = {
            // Lazy: every photo of a card that was taken out can be in the list.
            LazyColumn {
                item {
                    Text(
                        pluralStringResource(
                            Res.plurals.dedup_deleted_body,
                            result.deleted,
                            result.deleted,
                            formatSize(result.freedBytes),
                        ),
                    )
                }
                if (result.notDeleted.isNotEmpty()) {
                    val count = result.notDeleted.size
                    item {
                        Text(
                            pluralStringResource(Res.plurals.dedup_not_deleted, count, count),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                    items(result.notDeleted) { item ->
                        Text(
                            "${item.path.substringAfterLast('/')}: ${stringResource(item.reason.label)}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = actions.onClose, modifier = Modifier.testTag(DedupTestTags.DELETE_CLOSE)) {
                Text(stringResource(Res.string.dedup_close))
            }
        },
        dismissButton = {
            if (result.canRetry) {
                TextButton(onClick = actions.onRetry, modifier = Modifier.testTag(DedupTestTags.DELETE_RETRY)) {
                    Text(stringResource(Res.string.dedup_retry))
                }
            }
        },
    )
}

private val NotDeletedReason.label: StringResource
    get() = when (this) {
        NotDeletedReason.CHANGED -> Res.string.dedup_reason_changed
        NotDeletedReason.KEEPER_CHANGED -> Res.string.dedup_reason_keeper_changed
        NotDeletedReason.REFUSED -> Res.string.dedup_reason_refused
    }
