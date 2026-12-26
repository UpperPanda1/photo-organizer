package org.rafee_m.photo.feature.batch.rename

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.rename_example
import org.rafee_m.photo.feature.batch.resources.slice_all
import org.rafee_m.photo.feature.batch.resources.slice_bad
import org.rafee_m.photo.feature.batch.resources.slice_count
import org.rafee_m.photo.feature.batch.resources.slice_from
import org.rafee_m.photo.feature.batch.resources.slice_last
import org.rafee_m.photo.feature.batch.resources.slice_range
import org.rafee_m.photo.feature.batch.resources.slice_to

private enum class SliceKind(val label: StringResource) {
    ALL(Res.string.slice_all),
    LAST(Res.string.slice_last),
    RANGE(Res.string.slice_range),
}

private const val USUAL_COUNT = "4"

/** The fields of the dialog for `{name}`'s option: "-4", "5-8", "5-" or none. */
private data class SliceFields(val kind: SliceKind, val count: String, val from: String, val to: String) {
    val option: String?
        get() = when (kind) {
            SliceKind.ALL -> null
            SliceKind.LAST -> "-$count"
            SliceKind.RANGE -> "$from-$to"
        }

    companion object {
        /** Kept when the phone is turned. */
        val Saver = listSaver<SliceFields, String>(
            save = { listOf(it.kind.name, it.count, it.from, it.to) },
            restore = { SliceFields(SliceKind.valueOf(it[0]), count = it[1], from = it[2], to = it[3]) },
        )

        fun of(option: String?): SliceFields = when {
            option == null -> SliceFields(SliceKind.ALL, USUAL_COUNT, "1", "")
            option.startsWith('-') -> SliceFields(SliceKind.LAST, option.drop(1), "1", "")
            else -> SliceFields(
                SliceKind.RANGE,
                USUAL_COUNT,
                from = option.substringBefore('-'),
                to = option.substringAfter('-'),
            )
        }
    }
}

/** Which characters of the old name are kept, with the first photo as example. */
@Composable
internal fun SliceDialog(
    option: String?,
    sample: (String) -> String?,
    onOption: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var fields by rememberSaveable(stateSaver = SliceFields.Saver) { mutableStateOf(SliceFields.of(option)) }
    val chosen = fields.option
    val isValid = chosen == null || isValid("name", chosen)
    OptionDialog("name", isValid, { onOption(chosen) }, onDismiss) {
        Column(Modifier.selectableGroup()) {
            SliceKind.entries.forEach {
                ChoiceRow(stringResource(it.label), it == fields.kind, BatchTestTags.choice(it.name)) {
                    fields = fields.copy(kind = it)
                }
            }
        }
        if (fields.kind == SliceKind.LAST) {
            NumberField(
                fields.count,
                { fields = fields.copy(count = it) },
                Res.string.slice_count,
                BatchTestTags.SLICE_COUNT,
            )
        }
        if (fields.kind == SliceKind.RANGE) {
            NumberField(
                fields.from,
                { fields = fields.copy(from = it) },
                Res.string.slice_from,
                BatchTestTags.SLICE_FROM,
            )
            NumberField(fields.to, { fields = fields.copy(to = it) }, Res.string.slice_to, BatchTestTags.SLICE_TO)
        }
        SliceExample(chosen, isValid, sample)
    }
}

@Composable
private fun SliceExample(chosen: String?, isValid: Boolean, sample: (String) -> String?) {
    val (whole, slice) = remember(sample, chosen) {
        sample("{name}").orEmpty() to sample(if (chosen == null) "{name}" else "{name:$chosen}").orEmpty()
    }
    Text(
        if (isValid) stringResource(Res.string.rename_example, whole, slice) else stringResource(Res.string.slice_bad),
        color = if (isValid) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
    )
}
