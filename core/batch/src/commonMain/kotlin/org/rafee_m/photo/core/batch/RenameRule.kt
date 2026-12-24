package org.rafee_m.photo.core.batch

/** What decides who is numbered first. */
enum class OrderBy { DATE, NAME, MODIFIED, SIZE }

/** [byFolder]: one folder after the other (by name, always A to Z), and [by] within each. */
data class RenameOrder(
    val by: OrderBy = OrderBy.DATE,
    val ascending: Boolean = true,
    val byFolder: Boolean = false,
)

/** When [NamePart.Number] starts again at its first number. */
enum class NumberRestart { NEVER, FOLDER, DAY, MONTH }

enum class LetterCase {
    KEEP,
    LOWER,
    UPPER,

    /** Each Word Capitalised. */
    WORDS,
}

/** What a photo without a date taken gets where the pattern has a date. */
enum class NoDate { USE_MODIFIED, LEAVE_OUT }

/** What is added to the second photo that would get the same name: "a_2" or "a (2)". */
enum class SameNameStyle(internal val before: String, internal val after: String) {
    UNDERSCORE("_", ""),
    BRACKETS(" (", ")"),
}

/** Every [find] in the old name becomes [with] (nothing: removed). Plain text, no wildcards. */
data class Replacement(val find: String, val with: String, val ignoreCase: Boolean = false)

/**
 * Everything the user chose for a rename. One rule covers all ways to rename: adding text is `{name}` with text
 * around it, find and replace is `{name}` with [replacements].
 */
data class RenameRule(
    val pattern: NamePattern,
    /** Applied to the old name, one after the other, before the pattern takes it (or a slice of it). */
    val replacements: List<Replacement> = emptyList(),
    val order: RenameOrder = RenameOrder(),
    val restart: NumberRestart = NumberRestart.NEVER,
    val letterCase: LetterCase = LetterCase.KEEP,
    val noDate: NoDate = NoDate.USE_MODIFIED,
    val sameName: SameNameStyle = SameNameStyle.UNDERSCORE,
    /** ".JPG" becomes ".jpg". The type itself never changes. */
    val lowercaseExtension: Boolean = false,
)

private val RenameRule.restartsByDate get() = restart == NumberRestart.DAY || restart == NumberRestart.MONTH

/** Whether a photo's number depends on its date. */
internal val RenameRule.numbersByDate: Boolean
    get() = pattern.usesNumber && (order.by == OrderBy.DATE || restartsByDate)

/**
 * Whether [file] has to be opened for this rule: for the camera's clock or name, or since the system's index has no
 * date taken for it, which says little (Android leaves out many a date that is in the photo). Videos hold neither.
 */
fun RenameRule.needsCameraData(file: RenameFile): Boolean {
    val always = pattern.usesDate || pattern.usesCamera || restartsByDate
    val forOrder = order.by == OrderBy.DATE && file.takenMillis == null
    return (always || forOrder) && kindOf(extensionOf(file.name)) != FileKind.VIDEO
}
