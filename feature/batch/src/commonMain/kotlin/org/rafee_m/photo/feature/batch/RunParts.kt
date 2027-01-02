package org.rafee_m.photo.feature.batch

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.data.CleanFailure
import org.rafee_m.photo.feature.batch.clean.label
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.clean_failed_file
import org.rafee_m.photo.feature.batch.resources.run_stop

/** Progress that can only be stopped. */
@Composable
internal fun RunningDialog(title: String, progress: Float, stopTag: String, onStop: () -> Unit) = AlertDialog(
    onDismissRequest = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    title = { Text(title) },
    text = { LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth()) },
    confirmButton = {},
    dismissButton = { DialogButton(stringResource(Res.string.run_stop), stopTag, onStop) },
)

@Composable
internal fun DialogButton(label: String, tag: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.testTag(tag)) { Text(label) }
}

/** Names with reasons, under [title]; nothing when none [failed]. For a lazy list: that can be a whole batch. */
internal fun LazyListScope.failedPhotos(
    title: @Composable () -> String,
    failed: List<Pair<String, CleanFailure>>,
) {
    if (failed.isEmpty()) return
    item { Text(title()) }
    items(failed) { (name, reason) ->
        Text(
            stringResource(Res.string.clean_failed_file, name, stringResource(reason.label)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}
