package org.rafee_m.photo.feature.batch.rename

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.batch.PatternWord
import org.rafee_m.photo.core.batch.RenameItem
import org.rafee_m.photo.core.batch.Replacement
import org.rafee_m.photo.core.batch.insertWord
import org.rafee_m.photo.core.batch.patternWords
import org.rafee_m.photo.core.batch.withOption
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsLink
import org.rafee_m.photo.core.designsystem.component.SettingsRowSurface
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.rename_add_replacement
import org.rafee_m.photo.feature.batch.resources.rename_example
import org.rafee_m.photo.feature.batch.resources.rename_find
import org.rafee_m.photo.feature.batch.resources.rename_find_replace
import org.rafee_m.photo.feature.batch.resources.rename_ignore_case
import org.rafee_m.photo.feature.batch.resources.rename_insert
import org.rafee_m.photo.feature.batch.resources.rename_options
import org.rafee_m.photo.feature.batch.resources.rename_options_summary
import org.rafee_m.photo.feature.batch.resources.rename_remove_replacement
import org.rafee_m.photo.feature.batch.resources.rename_replace_with
import org.rafee_m.photo.feature.batch.resources.rename_sample_text
import org.rafee_m.photo.feature.batch.resources.rename_start_from

private const val MAX_REPLACEMENTS = 5

/** Old names of a preview whose pattern is being typed, or whose photos are still being read. */
private const val OUTDATED_ALPHA = 0.38f

/** The form, then the preview, in one list: the names stay in reach under the field. */
@Composable
internal fun FormAndPreview(
    state: RenameState,
    form: RenameForm,
    recent: List<String>,
    actions: RenameActions,
    onOptions: () -> Unit,
    padding: PaddingValues,
) {
    val draft = remember { FormDraft(form) }
    draft.onChange = actions.onChange
    var onlyNoted by rememberSaveable { mutableStateOf(false) }
    val preview = state.preview
    val first = preview?.first
    // Another function when the first photo, or what is known about it, changes: samples are worked out again.
    val sample = remember(first?.file) { { pattern: String -> actions.sample(pattern) } }
    val noted = preview?.noted.orEmpty()
    val shown = if (onlyNoted && noted.isNotEmpty()) noted else preview?.items.orEmpty()
    val outdated = state.problem != null || state.reading != null
    // Padded itself, not its content: a row scrolled to for TalkBack or a keyboard must not end up behind the bar.
    LazyColumn(Modifier.fillMaxSize().padding(padding).testTag(BatchTestTags.LIST)) {
        item(key = "starts") { StartPoints(form, draft) }
        item(key = "pattern") {
            PatternField(
                value = draft.pattern,
                onValueChange = draft::type,
                problem = state.problem,
                example = (preview?.items?.firstOrNull { it.changes } ?: first)?.example(),
                recent = recent,
                onRecent = { draft.type(TextFieldValue(it, TextRange(it.length))) },
                modifier = Modifier.padding(horizontal = 16.dp).focusRequester(draft.patternFocus),
            )
        }
        item(key = "words") { WordChips(draft::insert) }
        item(key = "options") { WordsAndOptions(draft, sample, chosenOptions(form, state.folders > 1), onOptions) }
        item(key = "preview") {
            PreviewHeader(
                order = form.order,
                onOrder = { order -> actions.onChange { it.inOrder(order) } },
                noted = noted.size,
                onlyNoted = onlyNoted,
                onOnlyNoted = { onlyNoted = it },
                canLeaveOut = actions.onToggle != null,
            )
        }
        items(shown, key = { it.file.path }, contentType = { "file" }) { item ->
            PreviewRow(
                item = item,
                showFolder = state.folders > 1,
                isLeftOut = item.file.path in state.leftOut,
                onToggle = actions.onToggle,
                modifier = Modifier.alpha(if (outdated) OUTDATED_ALPHA else 1f),
            )
        }
    }
}

@Composable
private fun RenameItem.example(): String = stringResource(Res.string.rename_example, file.name, newName)

/** What is being typed (cursor, a replacement still empty), passed on to the form with each change. */
internal class FormDraft(form: RenameForm) {
    var pattern by mutableStateOf(TextFieldValue(form.pattern, TextRange(form.pattern.length)))
        private set
    var replacements by mutableStateOf(form.replacements)
        private set

    /** The first "Find" field takes the keyboard when it appears. */
    var focusFind by mutableStateOf(false)
    val patternFocus = FocusRequester()
    var onChange: ((RenameForm) -> RenameForm) -> Unit = {}

    fun type(value: TextFieldValue) {
        val isNew = value.text != pattern.text
        pattern = value
        if (isNew) onChange { it.copy(pattern = value.text) }
    }

    fun insert(word: String) {
        val at = pattern.selection
        val edit = insertWord(pattern.text, at.min, at.max, word)
        type(TextFieldValue(edit.text, TextRange(edit.cursor)))
    }

    fun setOption(word: PatternWord, option: String?) {
        val text = withOption(pattern.text, word, option)
        type(TextFieldValue(text, TextRange(text.length)))
    }

    fun replace(change: (List<Replacement>) -> List<Replacement>) {
        replacements = change(replacements)
        val now = replacements
        onChange { it.copy(replacements = now) }
    }

    /** Fills in [start]; where something has to be typed, the keyboard opens there, with [sample] selected. */
    fun begin(start: StartPoint, form: RenameForm, sample: String) {
        val filled = start.fill(form, sample)
        val selected = if (start == StartPoint.TEXT_AND_NUMBER) TextRange(0, sample.length) else null
        pattern = TextFieldValue(filled.pattern, selected ?: TextRange(filled.pattern.length))
        replacements = filled.replacements
        onChange { start.fill(it, sample) }
        when (start) {
            StartPoint.TEXT_AND_NUMBER, StartPoint.ADD_TEXT -> patternFocus.requestFocus()
            StartPoint.FIND_AND_REPLACE -> focusFind = true
            else -> Unit
        }
    }
}

@Composable
private fun StartPoints(form: RenameForm, draft: FormDraft) {
    val sample = stringResource(Res.string.rename_sample_text)
    Text(
        stringResource(Res.string.rename_start_from),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
    ChipRow {
        StartPoint.entries.forEach { start ->
            SuggestionChip(
                onClick = { draft.begin(start, form, sample) },
                label = { Text(stringResource(start.label)) },
                modifier = Modifier.testTag(BatchTestTags.start(start.name)),
            )
        }
    }
}

/** Puts a word where the cursor is. */
@Composable
private fun WordChips(onInsert: (String) -> Unit) {
    ChipRow {
        WordLabels.forEach { (word, label) ->
            val name = stringResource(label)
            val action = stringResource(Res.string.rename_insert, name)
            AssistChip(
                onClick = { onInsert(word) },
                label = { Text(name) },
                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, Modifier.size(18.dp)) },
                modifier = Modifier.semantics { contentDescription = action }.testTag(BatchTestTags.insert(word)),
            )
        }
    }
}

/** One line that scrolls sideways, so the preview stays near the field. */
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) { content() }
}

/**
 * A row for each word that can be written another way, the replacements in the old name, and the other options, with
 * what is [chosen] there.
 */
@Composable
private fun WordsAndOptions(
    draft: FormDraft,
    sample: (String) -> String?,
    chosen: String?,
    onOptions: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    val words = remember(draft.pattern.text) { patternWords(draft.pattern.text) }
    SettingsGroup(Modifier.padding(top = 8.dp)) {
        words.forEachIndexed { index, word ->
            if (word.word in WordsWithOptions) {
                WordRow(word, sample, { editing = index }, Modifier.testTag(BatchTestTags.word(index)))
            }
        }
        if (words.any { it.word == "name" }) Replacements(draft)
        SettingsLink(
            title = stringResource(Res.string.rename_options),
            summary = chosen ?: stringResource(Res.string.rename_options_summary),
            icon = Icons.Rounded.Tune,
            onClick = onOptions,
            modifier = Modifier.testTag(BatchTestTags.OPTIONS),
        )
    }
    editing?.let(words::getOrNull)?.let { word ->
        WordDialog(
            word = word,
            sample = sample,
            onOption = {
                editing = null
                draft.setOption(word, it)
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun Replacements(draft: FormDraft) {
    val all = draft.replacements
    fun change(index: Int, new: Replacement) = draft.replace { it.toMutableList().apply { set(index, new) } }
    if (all.isEmpty()) {
        SettingsLink(
            title = stringResource(Res.string.rename_find_replace),
            icon = Icons.Rounded.FindReplace,
            opensPage = false,
            onClick = {
                draft.focusFind = true
                draft.replace { listOf(Replacement("", "")) }
            },
            modifier = Modifier.testTag(BatchTestTags.ADD_REPLACEMENT),
        )
        return
    }
    all.forEachIndexed { index, replacement ->
        ReplacementRow(
            replacement = replacement,
            index = index,
            takesFocus = draft.focusFind && index == all.lastIndex,
            onFocused = { draft.focusFind = false },
            onChange = { change(index, it) },
            onRemove = { draft.replace { it.filterIndexed { i, _ -> i != index } } },
        )
    }
    if (all.size < MAX_REPLACEMENTS && all.last().find.isNotEmpty()) {
        SettingsLink(
            title = stringResource(Res.string.rename_add_replacement),
            icon = Icons.Rounded.Add,
            opensPage = false,
            onClick = {
                draft.focusFind = true
                draft.replace { it + Replacement("", "") }
            },
            modifier = Modifier.testTag(BatchTestTags.ADD_REPLACEMENT),
        )
    }
}

@Composable
private fun ReplacementRow(
    replacement: Replacement,
    index: Int,
    takesFocus: Boolean,
    onFocused: () -> Unit,
    onChange: (Replacement) -> Unit,
    onRemove: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(takesFocus) {
        if (takesFocus) {
            focus.requestFocus()
            onFocused()
        }
    }
    SettingsRowSurface {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            OutlinedTextField(
                value = replacement.find,
                onValueChange = { onChange(replacement.copy(find = it)) },
                label = { Text(stringResource(Res.string.rename_find)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag(BatchTestTags.find(index)),
            )
            OutlinedTextField(
                value = replacement.with,
                onValueChange = { onChange(replacement.copy(with = it)) },
                label = { Text(stringResource(Res.string.rename_replace_with)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth().testTag(BatchTestTags.replaceWith(index)),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).toggleable(
                        value = replacement.ignoreCase,
                        role = Role.Checkbox,
                        onValueChange = { onChange(replacement.copy(ignoreCase = it)) },
                    ).padding(vertical = 12.dp),
                ) {
                    Checkbox(checked = replacement.ignoreCase, onCheckedChange = null)
                    Text(stringResource(Res.string.rename_ignore_case), Modifier.padding(start = 12.dp))
                }
                IconButton(onClick = onRemove, modifier = Modifier.testTag(BatchTestTags.removeReplacement(index))) {
                    Icon(Icons.Rounded.Close, stringResource(Res.string.rename_remove_replacement))
                }
            }
        }
    }
}
