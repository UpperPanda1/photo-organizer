package org.rafee_m.photo.core.batch

/** The longest file name Android's file systems take, in UTF-8 bytes. */
internal const val MAX_NAME_BYTES = 255

private const val MAX_BYTES_PER_CHAR = 3
private const val DELETE_CHAR = '\u007F'
private const val FORBIDDEN = "\"*/:<>?\\|"

/** What Android refuses in a file name on shared storage (its rule for FAT cards, used for every volume). */
internal fun Char.isForbiddenInNames(): Boolean = this < ' ' || this == DELETE_CHAR || this in FORBIDDEN

/** A value from a file (a camera's name, the old name) with forbidden characters replaced, as Android does. */
internal fun String.safeForNames(): String =
    if (none { it.isForbiddenInNames() }) this else map { if (it.isForbiddenInNames()) '_' else it }.joinToString("")

/** Without spaces around it, and without leading dots: they would hide the photo from every gallery. */
internal fun String.trimmedName(): String = trimStart { it == '.' || it.isWhitespace() }.trimEnd()

internal fun String.utf8Size(): Int = encodeToByteArray().size

/** False costs no encoding for the usual short name. */
internal fun String.isLongerThan(bytes: Int): Boolean = length * MAX_BYTES_PER_CHAR > bytes && utf8Size() > bytes

/** Without its last character; an emoji (two `Char`s) goes whole. */
internal fun String.dropLastCharacter(): String =
    if (length > 1 && last().isLowSurrogate()) dropLast(2) else dropLast(1)

/** The string's characters, an emoji counting as one. */
internal fun String.characters(): List<String> {
    val result = ArrayList<String>(length)
    var i = 0
    while (i < length) {
        val size = if (this[i].isHighSurrogate() && i + 1 < length) 2 else 1
        result += substring(i, i + size)
        i += size
    }
    return result
}

internal fun String.inCase(case: LetterCase): String = when (case) {
    LetterCase.KEEP -> this
    LetterCase.LOWER -> lowercase()
    LetterCase.UPPER -> uppercase()
    LetterCase.WORDS -> buildString(length) {
        var startsWord = true
        for (char in this@inCase) {
            append(if (startsWord) char.uppercaseChar() else char.lowercaseChar())
            startsWord = !char.isLetterOrDigit() && char != '\''
        }
    }
}
