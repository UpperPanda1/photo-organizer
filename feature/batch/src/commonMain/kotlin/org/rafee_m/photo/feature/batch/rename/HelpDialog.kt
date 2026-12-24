package org.rafee_m.photo.feature.batch.rename

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.batch_close
import org.rafee_m.photo.feature.batch.resources.help_camera
import org.rafee_m.photo.feature.batch.resources.help_date
import org.rafee_m.photo.feature.batch.resources.help_folder
import org.rafee_m.photo.feature.batch.resources.help_intro
import org.rafee_m.photo.feature.batch.resources.help_name
import org.rafee_m.photo.feature.batch.resources.help_number
import org.rafee_m.photo.feature.batch.resources.help_pairs
import org.rafee_m.photo.feature.batch.resources.help_size
import org.rafee_m.photo.feature.batch.resources.help_time
import org.rafee_m.photo.feature.batch.resources.help_type
import org.rafee_m.photo.feature.batch.resources.rename_help

private val Words = listOf(
    "{date}" to Res.string.help_date,
    "{time}" to Res.string.help_time,
    "{number}" to Res.string.help_number,
    "{name}" to Res.string.help_name,
    "{folder}" to Res.string.help_folder,
    "{camera}" to Res.string.help_camera,
    "{width} {height}" to Res.string.help_size,
    "{type}" to Res.string.help_type,
)

/** Every word of a pattern and how it can be written, for those who type them. */
@Composable
internal fun HelpDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(Res.string.rename_help)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(stringResource(Res.string.help_intro))
                Words.forEach { (word, meaning) ->
                    Column(Modifier.semantics(mergeDescendants = true) {}) {
                        Text(
                            word,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(stringResource(meaning), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(stringResource(Res.string.help_pairs))
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.batch_close)) } },
    )
}
