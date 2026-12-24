package org.rafee_m.photo.core.batch

/** A word in the text of a pattern: the characters from [start] until [end], braces included. */
data class PatternWord(val start: Int, val end: Int, val word: String, val option: String?)

/** A pattern's text while it is edited, and where the cursor is in it. */
data class PatternEdit(val text: String, val cursor: Int)

/** The words of [text] that mean something, also while the rest of it is not a valid pattern (yet). */
fun patternWords(text: String): List<PatternWord> = PatternParser(text).words()

/**
 * Puts `{word}` in place of the selection from [from] until [to] (equal: at the cursor), never inside another word:
 * one that is partly selected goes whole. Next to another word a `_` keeps the two apart.
 */
fun insertWord(text: String, from: Int, to: Int, word: String): PatternEdit {
    val words = patternWords(text)
    val touched = words.filter { it.start < to && it.end > from }
    // The cursor in a word, with nothing selected: after it.
    val after = if (from == to) touched.firstOrNull()?.end else null
    val start = after ?: minOf(from, touched.firstOrNull()?.start ?: from)
    val end = after ?: maxOf(to, touched.lastOrNull()?.end ?: to)
    val before = text.substring(0, start) + if (words.any { it.end == start }) WORD_SEPARATOR else ""
    val rest = (if (words.any { it.start == end }) WORD_SEPARATOR else "") + text.substring(end)
    val withWord = "$before{$word}"
    return PatternEdit(withWord + rest, withWord.length)
}

/**
 * One character of [before] was deleted, which gave [after]: when it was a brace of a word, the text without that
 * word. Null when nothing has to be added to what the user did.
 */
fun withoutBrokenWord(before: String, after: PatternEdit): PatternEdit? {
    val at = after.cursor
    val isDeletion = at in before.indices && before.removeRange(at, at + 1) == after.text
    val broken = if (isDeletion) patternWords(before).find { it.start == at || it.end - 1 == at } else null
    return broken?.let { PatternEdit(before.removeRange(it.start, it.end), it.start) }
}

/** [text] with another [option] for [word], one of its [patternWords]; null: as the word is without one. */
fun withOption(text: String, word: PatternWord, option: String?): String =
    text.replaceRange(word.start, word.end, if (option == null) "{${word.word}}" else "{${word.word}:$option}")

private const val WORD_SEPARATOR = "_"
