package org.rafee_m.photo.feature.batch.rename

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.batch.LetterCase
import org.rafee_m.photo.core.batch.NoDate
import org.rafee_m.photo.core.batch.NumberRestart
import org.rafee_m.photo.core.batch.OrderBy
import org.rafee_m.photo.core.batch.PatternProblem
import org.rafee_m.photo.core.batch.PatternResult
import org.rafee_m.photo.core.batch.RenameNote
import org.rafee_m.photo.core.batch.RenameOrder
import org.rafee_m.photo.core.batch.SameNameStyle
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.case_keep
import org.rafee_m.photo.feature.batch.resources.case_lower
import org.rafee_m.photo.feature.batch.resources.case_upper
import org.rafee_m.photo.feature.batch.resources.case_words
import org.rafee_m.photo.feature.batch.resources.no_date_leave
import org.rafee_m.photo.feature.batch.resources.no_date_modified
import org.rafee_m.photo.feature.batch.resources.note_empty_name
import org.rafee_m.photo.feature.batch.resources.note_modified_date
import org.rafee_m.photo.feature.batch.resources.note_no_date
import org.rafee_m.photo.feature.batch.resources.note_partner
import org.rafee_m.photo.feature.batch.resources.note_placed_by_modified
import org.rafee_m.photo.feature.batch.resources.note_same_name
import org.rafee_m.photo.feature.batch.resources.note_shortened
import org.rafee_m.photo.feature.batch.resources.note_value_missing
import org.rafee_m.photo.feature.batch.resources.problem_empty
import org.rafee_m.photo.feature.batch.resources.problem_forbidden
import org.rafee_m.photo.feature.batch.resources.problem_option
import org.rafee_m.photo.feature.batch.resources.problem_unknown
import org.rafee_m.photo.feature.batch.resources.problem_unpaired
import org.rafee_m.photo.feature.batch.resources.restart_day
import org.rafee_m.photo.feature.batch.resources.restart_folder
import org.rafee_m.photo.feature.batch.resources.restart_month
import org.rafee_m.photo.feature.batch.resources.restart_never
import org.rafee_m.photo.feature.batch.resources.same_brackets
import org.rafee_m.photo.feature.batch.resources.same_underscore
import org.rafee_m.photo.feature.batch.resources.set_restart_day
import org.rafee_m.photo.feature.batch.resources.set_restart_folder
import org.rafee_m.photo.feature.batch.resources.set_restart_month
import org.rafee_m.photo.feature.batch.resources.sort_largest
import org.rafee_m.photo.feature.batch.resources.sort_modified_newest
import org.rafee_m.photo.feature.batch.resources.sort_modified_oldest
import org.rafee_m.photo.feature.batch.resources.sort_name_az
import org.rafee_m.photo.feature.batch.resources.sort_name_za
import org.rafee_m.photo.feature.batch.resources.sort_newest
import org.rafee_m.photo.feature.batch.resources.sort_oldest
import org.rafee_m.photo.feature.batch.resources.sort_smallest
import org.rafee_m.photo.feature.batch.resources.start_add_text
import org.rafee_m.photo.feature.batch.resources.start_date_time
import org.rafee_m.photo.feature.batch.resources.start_folder_number
import org.rafee_m.photo.feature.batch.resources.start_replace
import org.rafee_m.photo.feature.batch.resources.start_text_number
import org.rafee_m.photo.feature.batch.resources.word_camera
import org.rafee_m.photo.feature.batch.resources.word_date
import org.rafee_m.photo.feature.batch.resources.word_folder
import org.rafee_m.photo.feature.batch.resources.word_height
import org.rafee_m.photo.feature.batch.resources.word_name
import org.rafee_m.photo.feature.batch.resources.word_number
import org.rafee_m.photo.feature.batch.resources.word_time
import org.rafee_m.photo.feature.batch.resources.word_type
import org.rafee_m.photo.feature.batch.resources.word_width

internal val StartPoint.label: StringResource
    get() = when (this) {
        StartPoint.DATE_AND_TIME -> Res.string.start_date_time
        StartPoint.TEXT_AND_NUMBER -> Res.string.start_text_number
        StartPoint.FOLDER_AND_NUMBER -> Res.string.start_folder_number
        StartPoint.ADD_TEXT -> Res.string.start_add_text
        StartPoint.FIND_AND_REPLACE -> Res.string.start_replace
    }

/** The words a pattern knows, in the order they are offered. */
internal val WordLabels: List<Pair<String, StringResource>> = listOf(
    "date" to Res.string.word_date,
    "time" to Res.string.word_time,
    "number" to Res.string.word_number,
    "name" to Res.string.word_name,
    "folder" to Res.string.word_folder,
    "camera" to Res.string.word_camera,
    "type" to Res.string.word_type,
    "width" to Res.string.word_width,
    "height" to Res.string.word_height,
)

internal val Orders: List<RenameOrder> =
    OrderBy.entries.flatMap { listOf(RenameOrder(it, ascending = true), RenameOrder(it, ascending = false)) }

internal val RenameOrder.label: StringResource
    get() = when (by) {
        OrderBy.DATE -> if (ascending) Res.string.sort_oldest else Res.string.sort_newest
        OrderBy.NAME -> if (ascending) Res.string.sort_name_az else Res.string.sort_name_za
        OrderBy.MODIFIED -> if (ascending) Res.string.sort_modified_oldest else Res.string.sort_modified_newest
        OrderBy.SIZE -> if (ascending) Res.string.sort_smallest else Res.string.sort_largest
    }

internal val NumberRestart.label: StringResource
    get() = when (this) {
        NumberRestart.NEVER -> Res.string.restart_never
        NumberRestart.FOLDER -> Res.string.restart_folder
        NumberRestart.DAY -> Res.string.restart_day
        NumberRestart.MONTH -> Res.string.restart_month
    }

/** The whole sentence, where the option's title is not beside it; null for the usual choice. */
internal val NumberRestart.inWords: StringResource?
    get() = when (this) {
        NumberRestart.NEVER -> null
        NumberRestart.FOLDER -> Res.string.set_restart_folder
        NumberRestart.DAY -> Res.string.set_restart_day
        NumberRestart.MONTH -> Res.string.set_restart_month
    }

internal val LetterCase.label: StringResource
    get() = when (this) {
        LetterCase.KEEP -> Res.string.case_keep
        LetterCase.LOWER -> Res.string.case_lower
        LetterCase.UPPER -> Res.string.case_upper
        LetterCase.WORDS -> Res.string.case_words
    }

internal val SameNameStyle.label: StringResource
    get() = when (this) {
        SameNameStyle.UNDERSCORE -> Res.string.same_underscore
        SameNameStyle.BRACKETS -> Res.string.same_brackets
    }

internal val NoDate.label: StringResource
    get() = when (this) {
        NoDate.USE_MODIFIED -> Res.string.no_date_modified
        NoDate.LEAVE_OUT -> Res.string.no_date_leave
    }

internal val RenameNote.label: StringResource
    get() = when (this) {
        RenameNote.MODIFIED_DATE_USED -> Res.string.note_modified_date
        RenameNote.PLACED_BY_MODIFIED -> Res.string.note_placed_by_modified
        RenameNote.NO_DATE -> Res.string.note_no_date
        RenameNote.EMPTY_NAME -> Res.string.note_empty_name
        RenameNote.SAME_NAME -> Res.string.note_same_name
        RenameNote.SHORTENED -> Res.string.note_shortened
        RenameNote.VALUE_MISSING -> Res.string.note_value_missing
        RenameNote.PARTNER_NOT_SELECTED -> Res.string.note_partner
    }

/** What is wrong with [pattern], in words. */
@Composable
internal fun PatternResult.Invalid.message(pattern: String): String {
    // A new pattern can arrive before its problem does.
    val part = pattern.substring(start.coerceAtMost(pattern.length), end.coerceAtMost(pattern.length))
    return when (problem) {
        PatternProblem.EMPTY -> stringResource(Res.string.problem_empty)
        PatternProblem.FORBIDDEN_CHARACTER -> stringResource(Res.string.problem_forbidden, part)
        PatternProblem.UNPAIRED_BRACE -> stringResource(Res.string.problem_unpaired)
        PatternProblem.UNKNOWN_WORD -> stringResource(Res.string.problem_unknown, part)
        PatternProblem.BAD_OPTION -> stringResource(Res.string.problem_option, part)
    }
}
