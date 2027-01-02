package org.rafee_m.photo.feature.batch.tags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.SettingsCustom
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsHeading
import org.rafee_m.photo.core.designsystem.component.SettingsRowSurface
import org.rafee_m.photo.core.designsystem.component.SettingsSwitch
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.Small
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.clean_keep_date
import org.rafee_m.photo.feature.batch.resources.tag_count
import org.rafee_m.photo.feature.batch.resources.tag_next_add
import org.rafee_m.photo.feature.batch.resources.tag_next_leave
import org.rafee_m.photo.feature.batch.resources.tag_next_remove
import org.rafee_m.photo.feature.batch.resources.tag_state_added
import org.rafee_m.photo.feature.batch.resources.tag_state_all
import org.rafee_m.photo.feature.batch.resources.tag_state_removed
import org.rafee_m.photo.feature.batch.resources.tag_state_some
import org.rafee_m.photo.feature.batch.resources.tags_add
import org.rafee_m.photo.feature.batch.resources.tags_field
import org.rafee_m.photo.feature.batch.resources.tags_field_hint
import org.rafee_m.photo.feature.batch.resources.tags_heading
import org.rafee_m.photo.feature.batch.resources.tags_keep_date_off
import org.rafee_m.photo.feature.batch.resources.tags_keep_date_on
import org.rafee_m.photo.feature.batch.resources.tags_none
import org.rafee_m.photo.feature.batch.resources.tags_recent
import org.rafee_m.photo.feature.batch.resources.tags_show_all
import org.rafee_m.photo.feature.batch.resources.tags_tap_hint

/** So many tags show at first: a selection can have hundreds, and the photos are below them. */
private const val TAGS_AT_FIRST = 20

/** Everything above the photos: the field, what becomes of each tag, tags used before, and the files' date. */
@Composable
internal fun TagChoices(
    state: TagState,
    form: TagForm,
    recent: List<String>,
    text: String,
    onText: (String) -> Unit,
    actions: TagsActions,
) {
    fun add(typed: String) {
        actions.onAdd(typed)
        onText("")
    }
    val suggestions = state.suggestions(recent)
    Column {
        SettingsHeading(stringResource(Res.string.tags_heading))
        SettingsGroup {
            SettingsRowSurface {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                ) {
                    TagField(text, onText, ::add)
                    // All at once, when they are known: chips that come one by one would jump about.
                    if (state.picked.isLooked) {
                        Chips(state) { chip ->
                            actions.onTap(chip)
                            if (form.isTyped(chip)) onText("")
                        }
                    }
                }
            }
            if (suggestions.isNotEmpty()) {
                SettingsCustom(title = stringResource(Res.string.tags_recent), icon = Icons.Rounded.Sell) {
                    ChipFlow {
                        suggestions.forEach { tag -> Suggestion(tag, onClick = { add(tag) }) }
                    }
                }
            }
            SettingsSwitch(
                title = stringResource(Res.string.clean_keep_date),
                summary = stringResource(
                    if (form.keepDate) Res.string.tags_keep_date_on else Res.string.tags_keep_date_off,
                ),
                icon = Icons.Rounded.History,
                checked = form.keepDate,
                onCheckedChange = actions.onKeepDate,
                modifier = Modifier.testTag(BatchTestTags.TAGS_KEEP_DATE),
            )
        }
    }
}

/** A comma, or a new line in pasted text, ends a tag: what is before it is added at once, the rest goes on. */
@Composable
private fun TagField(text: String, onText: (String) -> Unit, onAdd: (String) -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = text,
        onValueChange = { new ->
            val end = new.indexOfLast { it in TagEnds }
            if (end >= 0) {
                onAdd(new.substring(0, end))
                onText(new.substring(end + 1).trimStart())
            } else {
                onText(new)
            }
        },
        label = { Text(stringResource(Res.string.tags_field)) },
        supportingText = { Text(stringResource(Res.string.tags_field_hint)) },
        trailingIcon = if (text.isBlank()) {
            null
        } else {
            {
                IconButton(onClick = { onAdd(text) }, modifier = Modifier.testTag(BatchTestTags.TAGS_ADD)) {
                    Icon(Icons.Rounded.Add, stringResource(Res.string.tags_add))
                }
            }
        },
        maxLines = 3,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        // The keyboard stays for the next tag, and goes when there is none.
        keyboardActions = KeyboardActions(onDone = { if (text.isBlank()) focus.clearFocus() else onAdd(text) }),
        modifier = Modifier.fillMaxWidth().testTag(BatchTestTags.TAGS_FIELD),
    )
}

private const val TagEnds = ",;\n"

@Composable
private fun Chips(state: TagState, onTap: (TagChip) -> Unit) {
    var all by rememberSaveable { mutableStateOf(false) }
    val chips = state.chips
    if (state.picked.counts.isEmpty() && state.picked.chosen.isNotEmpty()) Small(stringResource(Res.string.tags_none))
    if (chips.isEmpty()) return
    // What is chosen is never hidden.
    val shown = if (all) {
        chips
    } else {
        chips.filterIndexed { i, chip -> i < TAGS_AT_FIRST || chip.isChosen }
    }
    ChipFlow {
        shown.forEach { Chip(it, state.picked.chosen.size, onTap) }
        if (shown.size < chips.size) {
            TextButton(onClick = { all = true }, modifier = Modifier.testTag(BatchTestTags.TAGS_SHOW_ALL)) {
                Text(stringResource(Res.string.tags_show_all, chips.size))
            }
        }
    }
    Small(stringResource(Res.string.tags_tap_hint))
}

@Composable
private fun ChipFlow(content: @Composable () -> Unit) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.fillMaxWidth(),
) { content() }

/** Filled: the photos will have it. Outlined: as it is, on some. Struck through: it goes. */
@Composable
private fun Chip(chip: TagChip, photos: Int, onTap: (TagChip) -> Unit) {
    val goes = chip.mark == TagMark.REMOVED
    val says = when (chip.mark) {
        TagMark.ON_ALL -> stringResource(Res.string.tag_state_all)
        TagMark.ON_SOME -> pluralStringResource(Res.plurals.tag_state_some, photos, chip.photos, photos)
        TagMark.ADDED -> stringResource(Res.string.tag_state_added)
        TagMark.REMOVED -> stringResource(Res.string.tag_state_removed)
    }
    val next = stringResource(
        when (chip.next) {
            TagMark.ADDED -> Res.string.tag_next_add
            TagMark.REMOVED -> Res.string.tag_next_remove
            else -> Res.string.tag_next_leave
        },
    )
    val colour = if (goes) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    FilterChip(
        selected = chip.mark == TagMark.ON_ALL || chip.mark == TagMark.ADDED,
        onClick = { onTap(chip) },
        label = {
            Row {
                Text(
                    chip.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (goes) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f, fill = false),
                )
                // Apart, so that a long tag does not hide it.
                if (chip.mark == TagMark.ON_SOME) Text(stringResource(Res.string.tag_count, chip.photos), maxLines = 1)
            }
        },
        leadingIcon = chip.mark.icon?.let { { MarkIcon(it) } },
        colors = FilterChipDefaults.filterChipColors(labelColor = colour, iconColor = colour),
        modifier = Modifier
            .testTag(BatchTestTags.tag(chip.label))
            // "Checked" alone would not say which of the four it is.
            .semantics {
                stateDescription = says
                onClick(label = next, action = null)
            },
    )
}

@Composable
private fun MarkIcon(icon: ImageVector) =
    Icon(icon, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize))

private val TagChip.isChosen get() = mark == TagMark.ADDED || mark == TagMark.REMOVED

private val TagMark.icon: ImageVector?
    get() = when (this) {
        TagMark.ON_ALL -> Icons.Rounded.Check
        TagMark.ON_SOME -> null
        TagMark.ADDED -> Icons.Rounded.Add
        TagMark.REMOVED -> Icons.Rounded.Remove
    }

@Composable
private fun Suggestion(tag: String, onClick: () -> Unit) {
    val action = "${stringResource(Res.string.tags_add)} $tag"
    SuggestionChip(
        onClick = onClick,
        label = { Text(tag, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag(BatchTestTags.recentTag(tag)).semantics { contentDescription = action },
    )
}
