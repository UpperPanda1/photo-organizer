package org.rafee_m.photo.feature.batch.rename

import org.rafee_m.photo.core.batch.LetterCase
import org.rafee_m.photo.core.batch.NamePattern
import org.rafee_m.photo.core.batch.NoDate
import org.rafee_m.photo.core.batch.NumberRestart
import org.rafee_m.photo.core.batch.RenameOrder
import org.rafee_m.photo.core.batch.RenameRule
import org.rafee_m.photo.core.batch.Replacement
import org.rafee_m.photo.core.batch.SameNameStyle

/** Every choice on the rename screen, as the user made it: [pattern] may be half typed, a replacement empty. */
data class RenameForm(
    val pattern: String = "{date}_{time}",
    val replacements: List<Replacement> = emptyList(),
    val order: RenameOrder = RenameOrder(),
    val restart: NumberRestart = NumberRestart.NEVER,
    val letterCase: LetterCase = LetterCase.KEEP,
    val noDate: NoDate = NoDate.USE_MODIFIED,
    val sameName: SameNameStyle = SameNameStyle.UNDERSCORE,
    val lowercaseExtension: Boolean = false,
) {
    /** In [new] order; one folder after the other stays a choice of its own. */
    fun inOrder(new: RenameOrder) = copy(order = new.copy(byFolder = order.byFolder))

    /** The rule with [parsed], this form's pattern. A restart without a number in the name would only cost reading. */
    fun toRule(parsed: NamePattern) = RenameRule(
        pattern = parsed,
        replacements = replacements.filter { it.find.isNotEmpty() },
        order = order,
        restart = if (parsed.usesNumber) restart else NumberRestart.NEVER,
        letterCase = letterCase,
        noDate = noDate,
        sameName = sameName,
        lowercaseExtension = lowercaseExtension,
    )
}

/** The usual ways to rename: each fills in the form, which can then be changed freely. */
enum class StartPoint {
    DATE_AND_TIME,
    TEXT_AND_NUMBER,
    FOLDER_AND_NUMBER,
    ADD_TEXT,
    FIND_AND_REPLACE,
    ;

    /** [form] begun this way; [text] is the sample text the user types over. */
    fun fill(form: RenameForm, text: String): RenameForm = form.copy(
        pattern = when (this) {
            DATE_AND_TIME -> "{date}_{time}"
            TEXT_AND_NUMBER -> "${text}_{number}"
            FOLDER_AND_NUMBER -> "{folder}_{number}"
            ADD_TEXT, FIND_AND_REPLACE -> "{name}"
        },
        replacements = if (this == FIND_AND_REPLACE) listOf(Replacement("", "")) else emptyList(),
        restart = if (this == FOLDER_AND_NUMBER) NumberRestart.FOLDER else NumberRestart.NEVER,
    )
}
