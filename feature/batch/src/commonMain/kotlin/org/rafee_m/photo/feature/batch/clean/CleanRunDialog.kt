package org.rafee_m.photo.feature.batch.clean

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.RunningDialog
import org.rafee_m.photo.feature.batch.failedPhotos
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.batch_close
import org.rafee_m.photo.feature.batch.resources.clean_done_copies
import org.rafee_m.photo.feature.batch.resources.clean_done_failed
import org.rafee_m.photo.feature.batch.resources.clean_done_replaced
import org.rafee_m.photo.feature.batch.resources.clean_done_title
import org.rafee_m.photo.feature.batch.resources.clean_failed_title
import org.rafee_m.photo.feature.batch.resources.clean_go_on
import org.rafee_m.photo.feature.batch.resources.clean_running
import org.rafee_m.photo.feature.batch.resources.clean_stopped_title

/** While running: progress that can only be stopped. Afterwards: what was done, and each photo that failed. */
@Composable
fun CleanRunDialog(run: CleanRun, actions: CleanRunActions) = when (run) {
    CleanRun.Idle -> Unit
    is CleanRun.Running -> RunningDialog(
        title = stringResource(Res.string.clean_running, run.done, run.total),
        progress = run.done.toFloat() / run.total,
        stopTag = BatchTestTags.CLEAN_STOP,
        onStop = actions.onStop,
    )
    is CleanRun.Finished -> Result(run, actions)
}

@Composable
private fun Result(run: CleanRun.Finished, actions: CleanRunActions) {
    val title = when {
        run.wasStopped -> Res.string.clean_stopped_title
        run.done == 0 -> Res.string.clean_failed_title
        else -> Res.string.clean_done_title
    }
    AlertDialog(
        onDismissRequest = actions.onClose,
        title = { Text(stringResource(title)) },
        text = {
            // Lazy: every photo of a batch can be in the list.
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (run.done > 0) {
                    item {
                        val done = if (run.asCopies) Res.plurals.clean_done_copies else Res.plurals.clean_done_replaced
                        Text(pluralStringResource(done, run.done, run.done))
                    }
                }
                failedPhotos(
                    { pluralStringResource(Res.plurals.clean_done_failed, run.failed.size, run.failed.size) },
                    run.failed,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = actions.onClose, modifier = Modifier.testTag(BatchTestTags.CLEAN_CLOSE)) {
                Text(stringResource(Res.string.batch_close))
            }
        },
        dismissButton = if (run.rest.isEmpty()) {
            null
        } else {
            {
                TextButton(onClick = actions.onRest, modifier = Modifier.testTag(BatchTestTags.CLEAN_REST)) {
                    Text(pluralStringResource(Res.plurals.clean_go_on, run.rest.size, run.rest.size))
                }
            }
        },
    )
}
