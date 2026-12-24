package org.rafee_m.photo.feature.batch.rename

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.number_auto
import org.rafee_m.photo.feature.batch.resources.number_auto_summary
import org.rafee_m.photo.feature.batch.resources.number_bad
import org.rafee_m.photo.feature.batch.resources.number_first
import org.rafee_m.photo.feature.batch.resources.number_series
import org.rafee_m.photo.feature.batch.resources.number_step

/** Automatic numbers, or the first one as it should look and how far apart they are. */
@Composable
internal fun NumberDialog(option: String?, onOption: (String?) -> Unit, onDismiss: () -> Unit) {
    var automatic by rememberSaveable { mutableStateOf(option == null) }
    var first by rememberSaveable { mutableStateOf(numberFields(option).first) }
    var step by rememberSaveable { mutableStateOf(numberFields(option).second) }
    val typed = if (step == "1") first else "$first+$step"
    val series = series(first, step)
    val isValid = automatic || (series != null && isValid("number", typed))
    OptionDialog("number", isValid, { onOption(typed.takeIf { !automatic }) }, onDismiss) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .toggleable(automatic, role = Role.Switch, onValueChange = { automatic = it })
                .testTag(BatchTestTags.NUMBER_AUTO),
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(stringResource(Res.string.number_auto), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(Res.string.number_auto_summary), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = automatic, onCheckedChange = null)
        }
        if (!automatic) {
            NumberField(first, { first = it }, Res.string.number_first, BatchTestTags.NUMBER_FIRST)
            NumberField(step, { step = it }, Res.string.number_step, BatchTestTags.NUMBER_STEP)
            Text(
                if (isValid) series.orEmpty() else stringResource(Res.string.number_bad),
                color = if (isValid) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** "010+5" → "010" and "5"; what a first change starts from when there is none. */
internal fun numberFields(option: String?): Pair<String, String> =
    (option ?: "001").let { it.substringBefore('+') to it.substringAfter('+', "1") }

/** The first three numbers as they will look, null when [first] or [step] is no number. */
@Composable
internal fun series(first: String, step: String): String? {
    val start = first.toLongOrNull()
    val by = step.toLongOrNull()
    if (start == null || by == null) return null
    val (a, b, c) = List(SHOWN_NUMBERS) { (start + it * by).toString().padStart(first.length, '0') }
    return stringResource(Res.string.number_series, a, b, c)
}

private const val SHOWN_NUMBERS = 3
