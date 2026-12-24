package org.rafee_m.photo.feature.batch.rename

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.batch.NamePattern
import org.rafee_m.photo.core.batch.PatternResult
import org.rafee_m.photo.core.batch.PatternWord
import org.rafee_m.photo.core.designsystem.component.SettingsLink
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.batch_cancel
import org.rafee_m.photo.feature.batch.resources.batch_ok
import org.rafee_m.photo.feature.batch.resources.number_auto_summary
import org.rafee_m.photo.feature.batch.resources.word_format
import org.rafee_m.photo.feature.batch.resources.word_format_bad

private val DateFormats = listOf(
    "YYYYMMDD",
    "YYYY-MM-DD",
    "YYYY.MM.DD",
    "DD-MM-YYYY",
    "DD MMMM YYYY",
    "YYYY-MM",
    "YYYY",
)
private val TimeFormats = listOf("hhmmss", "hh-mm-ss", "hh.mm.ss", "hhmm", "hhmmssfff")

/** What `{date}` and `{time}` mean without an option. */
private val DefaultFormats = mapOf("date" to DateFormats.first(), "time" to TimeFormats.first())

internal val WordsWithOptions = setOf("date", "time", "number", "name")

/** The row for the options of one [word]: what it is, and what it gives for the first photo. */
@Composable
internal fun WordRow(word: PatternWord, sample: (String) -> String?, onClick: () -> Unit, modifier: Modifier) {
    val summary = if (word.word == "number") {
        val (first, step) = numberFields(word.option)
        if (word.option == null) stringResource(Res.string.number_auto_summary) else series(first, step).orEmpty()
    } else {
        remember(sample, word.word, word.option) { sample(word.asText()) }.orEmpty()
    }
    SettingsLink(
        title = stringResource(WordLabels.first { it.first == word.word }.second),
        summary = summary,
        icon = when (word.word) {
            "date" -> Icons.Rounded.CalendarMonth
            "time" -> Icons.Rounded.Schedule
            "number" -> Icons.Rounded.Tag
            else -> Icons.Rounded.TextFields
        },
        onClick = onClick,
        opensPage = false,
        modifier = modifier,
    )
}

/** Asks how [word] is written; [onOption] gets its new option (null: none). */
@Composable
internal fun WordDialog(
    word: PatternWord,
    sample: (String) -> String?,
    onOption: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    when (word.word) {
        "number" -> NumberDialog(word.option, onOption, onDismiss)
        "name" -> SliceDialog(word.option, sample, onOption, onDismiss)
        else -> FormatDialog(word, sample, onOption, onDismiss)
    }
}

/** A list of usual formats, each as it looks for the first photo, and a field for any other. */
@Composable
private fun FormatDialog(
    word: PatternWord,
    sample: (String) -> String?,
    onOption: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val default = DefaultFormats.getValue(word.word)
    var format by rememberSaveable { mutableStateOf(word.option ?: default) }
    val isValid = isValid(word.word, format)
    OptionDialog(word.word, isValid, { onOption(format.takeIf { it != default }) }, onDismiss) {
        Column(Modifier.selectableGroup()) {
            (if (word.word == "date") DateFormats else TimeFormats).forEach { choice ->
                val text = remember(sample, choice) { sample("{${word.word}:$choice}") } ?: choice
                ChoiceRow(text, selected = choice == format, tag = BatchTestTags.choice(choice)) { format = choice }
            }
        }
        OutlinedTextField(
            value = format,
            onValueChange = { format = it },
            label = { Text(stringResource(Res.string.word_format)) },
            supportingText = {
                val shown = remember(sample, format) { sample("{${word.word}:$format}") }
                Text(if (isValid) shown.orEmpty() else stringResource(Res.string.word_format_bad))
            },
            isError = !isValid,
            singleLine = true,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth().testTag(BatchTestTags.WORD_FORMAT),
        )
    }
}

@Composable
internal fun OptionDialog(
    word: String,
    isValid: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        // At the platform's width, Android measures the window twice, at two widths, and a text field answers each new
        // width with another layout: the dialog never came to rest (seen in tests, see CHANGES.md 2026-12-24).
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(24.dp),
        title = { Text(stringResource(WordLabels.first { it.first == word }.second)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) { content() }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = isValid, modifier = Modifier.testTag(BatchTestTags.WORD_OK)) {
                Text(stringResource(Res.string.batch_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.batch_cancel)) } },
    )
}

@Composable
internal fun ChoiceRow(text: String, selected: Boolean, tag: String, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .testTag(tag),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text, modifier = Modifier.padding(start = 16.dp))
    }
}

@Composable
internal fun NumberField(value: String, onValueChange: (String) -> Unit, label: StringResource, tag: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { typed -> onValueChange(typed.filter { it in '0'..'9' }) },
        label = { Text(stringResource(label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

internal fun isValid(word: String, option: String) = NamePattern.parse("{$word:$option}") is PatternResult.Valid

private fun PatternWord.asText() = if (option == null) "{$word}" else "{$word:$option}"
