package org.rafee_m.photo.feature.batch.tags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.DialogButton
import org.rafee_m.photo.feature.batch.RunningDialog
import org.rafee_m.photo.feature.batch.failedPhotos
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.batch_close
import org.rafee_m.photo.feature.batch.resources.batch_undo
import org.rafee_m.photo.feature.batch.resources.clean_done_failed
import org.rafee_m.photo.feature.batch.resources.clean_done_title
import org.rafee_m.photo.feature.batch.resources.clean_go_on
import org.rafee_m.photo.feature.batch.resources.clean_stopped_title
import org.rafee_m.photo.feature.batch.resources.run_undone_title
import org.rafee_m.photo.feature.batch.resources.tags_done
import org.rafee_m.photo.feature.batch.resources.tags_failed_title
import org.rafee_m.photo.feature.batch.resources.tags_not_undone
import org.rafee_m.photo.feature.batch.resources.tags_not_undone_title
import org.rafee_m.photo.feature.batch.resources.tags_running
import org.rafee_m.photo.feature.batch.resources.tags_undo_note
import org.rafee_m.photo.feature.batch.resources.tags_undo_rest
import org.rafee_m.photo.feature.batch.resources.tags_undoing
import org.rafee_m.photo.feature.batch.resources.tags_undone

/** While running: progress that can only be stopped. Afterwards: what was done, with Undo, and what failed. */
@Composable
fun TagRunDialog(run: TagRun, actions: TagRunActions) = when (run) {
    is TagRun.Idle -> Unit
    is TagRun.Running -> RunningDialog(
        title = stringResource(
            if (run.undoing) Res.string.tags_undoing else Res.string.tags_running,
            run.done,
            run.total,
        ),
        progress = run.done.toFloat() / run.total,
        stopTag = BatchTestTags.TAGS_STOP,
        onStop = actions.onStop,
    )
    is TagRun.Finished -> Finished(run, actions)
    is TagRun.Undone -> Undone(run, actions)
}

@Composable
private fun Finished(run: TagRun.Finished, actions: TagRunActions) = Result(
    title = when {
        run.wasStopped -> Res.string.clean_stopped_title
        run.done == 0 -> Res.string.tags_failed_title
        else -> Res.string.clean_done_title
    },
    onClose = actions.onClose,
    others = {
        if (run.rest.isNotEmpty()) {
            val label = pluralStringResource(Res.plurals.clean_go_on, run.rest.size, run.rest.size)
            DialogButton(label, BatchTestTags.TAGS_REST, actions.onRest)
        }
        if (run.canUndo) {
            DialogButton(stringResource(Res.string.batch_undo), BatchTestTags.TAGS_UNDO, actions.onUndo)
        }
    },
) {
    if (run.done > 0) item { Text(pluralStringResource(Res.plurals.tags_done, run.done, run.done)) }
    if (run.canUndo) item { Text(stringResource(Res.string.tags_undo_note)) }
    failedPhotos(
        { pluralStringResource(Res.plurals.clean_done_failed, run.failed.size, run.failed.size) },
        run.failed,
    )
}

@Composable
private fun Undone(run: TagRun.Undone, actions: TagRunActions) = Result(
    title = when {
        run.wasStopped -> Res.string.clean_stopped_title
        run.done == 0 -> Res.string.tags_not_undone_title
        else -> Res.string.run_undone_title
    },
    onClose = actions.onClose,
    others = {
        if (run.rest > 0) {
            val label = pluralStringResource(Res.plurals.tags_undo_rest, run.rest, run.rest)
            DialogButton(label, BatchTestTags.TAGS_UNDO, actions.onUndo)
        }
    },
) {
    if (run.done > 0) item { Text(pluralStringResource(Res.plurals.tags_undone, run.done, run.done)) }
    failedPhotos(
        { pluralStringResource(Res.plurals.tags_not_undone, run.failed.size, run.failed.size) },
        run.failed,
    )
    if (run.rest > 0) item { Text(stringResource(Res.string.tags_undo_note)) }
}

/** A tap beside it does not close it: with the result goes the way back. */
@Composable
private fun Result(
    title: StringResource,
    onClose: () -> Unit,
    others: @Composable () -> Unit,
    content: LazyListScope.() -> Unit,
) = AlertDialog(
    onDismissRequest = onClose,
    properties = DialogProperties(dismissOnClickOutside = false),
    title = { Text(stringResource(title)) },
    // Lazy: every photo of a batch can be in the list.
    text = { LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), content = content) },
    confirmButton = { DialogButton(stringResource(Res.string.batch_close), BatchTestTags.TAGS_CLOSE, onClose) },
    dismissButton = others,
)
