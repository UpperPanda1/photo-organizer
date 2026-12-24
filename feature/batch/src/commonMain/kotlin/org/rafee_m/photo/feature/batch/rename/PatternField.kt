package org.rafee_m.photo.feature.batch.rename

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.batch.PatternEdit
import org.rafee_m.photo.core.batch.PatternProblem
import org.rafee_m.photo.core.batch.PatternResult
import org.rafee_m.photo.core.batch.patternWords
import org.rafee_m.photo.core.batch.withoutBrokenWord
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.rename_pattern
import org.rafee_m.photo.feature.batch.resources.rename_recent

/**
 * The field for the pattern: words in colour, a problem underlined and explained below, else an [example]. Deleting
 * into a word removes it whole. [recent] patterns are offered in a menu at its end.
 */
@Composable
internal fun PatternField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    problem: PatternResult.Invalid?,
    example: String?,
    recent: List<String>,
    onRecent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = WordColours(
        word = MaterialTheme.colorScheme.onPrimaryContainer,
        wordBackground = MaterialTheme.colorScheme.primaryContainer,
        wrong = MaterialTheme.colorScheme.error,
        problem = problem?.takeIf { it.problem != PatternProblem.EMPTY },
    )
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(afterEdit(value, it)) },
        label = { Text(stringResource(Res.string.rename_pattern)) },
        isError = problem != null,
        supportingText = { Text(problem?.message(value.text) ?: example.orEmpty()) },
        trailingIcon = if (recent.isEmpty()) null else ({ RecentMenu(recent, onRecent) }),
        visualTransformation = colours,
        maxLines = 4,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        modifier = modifier.fillMaxWidth().testTag(BatchTestTags.PATTERN),
    )
}

@Composable
private fun RecentMenu(recent: List<String>, onRecent: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.testTag(BatchTestTags.RECENT)) {
            Icon(Icons.Rounded.History, stringResource(Res.string.rename_recent))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            recent.forEach { pattern ->
                DropdownMenuItem(
                    text = { Text(pattern) },
                    onClick = {
                        open = false
                        onRecent(pattern)
                    },
                )
            }
        }
    }
}

/** [new] as the user typed it, without line breaks, and without a word a deletion cut into. */
internal fun afterEdit(old: TextFieldValue, new: TextFieldValue): TextFieldValue {
    if ('\n' in new.text) {
        val cursor = new.selection.start - new.text.substring(0, new.selection.start).count { it == '\n' }
        return TextFieldValue(new.text.replace("\n", ""), TextRange(cursor))
    }
    val whole = if (new.selection.collapsed) {
        withoutBrokenWord(old.text, PatternEdit(new.text, new.selection.start))
    } else {
        null
    }
    return whole?.let { TextFieldValue(it.text, TextRange(it.cursor)) } ?: new
}

/** Colours the words of a pattern and underlines what is wrong. The characters stay the same, and so do places. */
private data class WordColours(
    val word: Color,
    val wordBackground: Color,
    val wrong: Color,
    val problem: PatternResult.Invalid?,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val coloured = buildAnnotatedString {
            append(text)
            patternWords(text.text).forEach {
                addStyle(SpanStyle(color = word, background = wordBackground), it.start, it.end)
            }
            // The field can already hold a newer text than the one the problem was found in.
            problem?.takeIf { it.end <= text.length }?.let {
                addStyle(SpanStyle(color = wrong, textDecoration = TextDecoration.Underline), it.start, it.end)
            }
        }
        return TransformedText(coloured, OffsetMapping.Identity)
    }
}
