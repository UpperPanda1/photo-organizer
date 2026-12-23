package org.rafee_m.photo.core.batch

/** One piece of a [NamePattern]. */
sealed interface NamePart {
    data class Text(val text: String) : NamePart

    /** The name the file has now, without its extension: all of it, or the characters of [slice]. */
    data class OldName(val slice: Slice? = null) : NamePart

    /** The date and time, written as [format] says (see [TimeFormat]). */
    data class Time(val format: TimeFormat) : NamePart

    /**
     * The place in the order: [start], then [step] more for each photo, with at least [digits] digits
     * ([AUTO_DIGITS]: as many as the batch needs).
     */
    data class Number(val start: Int = 1, val step: Int = 1, val digits: Int = AUTO_DIGITS) : NamePart

    data class Field(val field: FileField) : NamePart

    companion object {
        const val AUTO_DIGITS = 0
    }
}

/** Characters [first]..[last], counted from 1 ([last] null: to the end); or, with [fromEnd], the last [first] ones. */
data class Slice(val first: Int, val last: Int?, val fromEnd: Boolean = false) {
    internal fun of(name: String): String {
        val characters = name.characters()
        val slice = when {
            fromEnd -> characters.takeLast(first)
            last == null -> characters.drop(first - 1)
            else -> characters.subList(0, minOf(last, characters.size)).drop(first - 1)
        }
        return slice.joinToString("")
    }
}

/** A value of the file, by the word that stands for it in a pattern. */
enum class FileField(internal val word: String) {
    FOLDER("folder"),
    CAMERA("camera"),
    WIDTH("width"),
    HEIGHT("height"),

    /** IMG or VID, as cameras name files. */
    TYPE("type"),
}

/** Why a pattern cannot be used; the range in [PatternResult.Invalid] says where. */
enum class PatternProblem {
    EMPTY,

    /** A character Android does not allow in names. */
    FORBIDDEN_CHARACTER,

    /** A `{` without its `}`, or a `}` alone. */
    UNPAIRED_BRACE,
    UNKNOWN_WORD,

    /** What follows the colon does not fit the word. */
    BAD_OPTION,
}

sealed interface PatternResult {
    data class Valid(val pattern: NamePattern) : PatternResult

    /** The characters from [start] until [end] (exclusive) are the problem. */
    data class Invalid(val problem: PatternProblem, val start: Int, val end: Int) : PatternResult
}

/**
 * How new names are built: text as typed, and words in braces that stand for something of each file.
 *
 * | Written | Gives |
 * |---|---|
 * | `{date}` `{time}` | 20250220, 141503 |
 * | `{date:YYYY-MM-DD}` | any order of YYYY YY MMMM MMM MM DD hh mm ss fff, with other signs between |
 * | `{number}` | 1, 2, 3 … with as many digits as the batch needs |
 * | `{number:001}` `{number:010+10}` | the first number as it should look; + the step |
 * | `{name}` | the old name |
 * | `{name:5-8}` `{name:5-}` `{name:-4}` | its characters 5 to 8, from 5 on, the last 4 |
 * | `{folder}` `{camera}` `{width}` `{height}` `{type}` | see [FileField] |
 *
 * The text is read once into [parts], so nothing in a file's own name is ever taken for a word. [text] is what to
 * store: reading it again gives the same pattern.
 */
class NamePattern private constructor(val text: String, internal val parts: List<NamePart>) {
    val usesDate: Boolean get() = parts.any { it is NamePart.Time }
    val usesNumber: Boolean get() = parts.any { it is NamePart.Number }
    val usesCamera: Boolean get() = NamePart.Field(FileField.CAMERA) in parts

    override fun equals(other: Any?) = other is NamePattern && other.text == text

    override fun hashCode() = text.hashCode()

    override fun toString() = text

    companion object {
        /** Reads what the user typed: the pattern, or the first problem in it and where that is. */
        fun parse(text: String): PatternResult = PatternParser(text).parse { NamePattern(text, it) }
    }
}
