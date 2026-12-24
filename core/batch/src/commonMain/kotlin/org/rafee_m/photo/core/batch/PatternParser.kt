package org.rafee_m.photo.core.batch

/** Reads the text of a [NamePattern]: braces and words, then each word's option. */
internal class PatternParser(private val text: String) {
    fun parse(create: (List<NamePart>) -> NamePattern): PatternResult {
        val parts = mutableListOf<NamePart>()
        var problem = if (text.isBlank()) PatternResult.Invalid(PatternProblem.EMPTY, 0, text.length) else null
        var at = 0
        while (at < text.length && problem == null) {
            val end = tokenEnd(at)
            val token = text.substring(at, end)
            val part = if (isSound(token)) partOf(token) else null
            if (part != null) parts += part else problem = problemIn(token, at)
            at = end
        }
        return problem ?: PatternResult.Valid(create(parts))
    }

    /** The words in the text that are sound, whatever is around them. */
    fun words(): List<PatternWord> {
        val words = mutableListOf<PatternWord>()
        var at = 0
        while (at < text.length) {
            val end = tokenEnd(at)
            val token = text.substring(at, end)
            if (token.startsWith('{') && isSound(token) && partOf(token) != null) {
                words += PatternWord(at, end, wordOf(token), optionOf(token))
            }
            at = end
        }
        return words
    }

    /** Just after the braces that open at [at], or after the text up to the next brace. */
    private fun tokenEnd(at: Int): Int {
        val next = text.indexOfAny(Braces, if (text[at] == '{') at + 1 else at)
        return when {
            text[at] == '}' -> at + 1
            next < 0 -> text.length
            text[at] == '{' && text[next] == '}' -> next + 1
            else -> next
        }
    }

    /** Text without forbidden characters, or a word in a pair of braces. */
    private fun isSound(token: String): Boolean = when (token.first()) {
        '{' -> token.length > 1 && token.last() == '}'
        '}' -> false
        else -> token.none { it.isForbiddenInNames() }
    }

    private fun problemIn(token: String, at: Int): PatternResult.Invalid {
        val problem = when {
            token.first() !in Braces -> PatternProblem.FORBIDDEN_CHARACTER
            !isSound(token) -> PatternProblem.UNPAIRED_BRACE
            partOf(token.removeSuffix("}").substringBefore(':') + "}") == null -> PatternProblem.UNKNOWN_WORD
            else -> PatternProblem.BAD_OPTION
        }
        if (problem != PatternProblem.FORBIDDEN_CHARACTER) return PatternResult.Invalid(problem, at, at + token.length)
        val sign = at + token.indexOfFirst { it.isForbiddenInNames() }
        return PatternResult.Invalid(problem, sign, sign + 1)
    }

    private fun partOf(token: String): NamePart? {
        if (!token.startsWith('{')) return NamePart.Text(token)
        val word = wordOf(token)
        val option = optionOf(token)
        return when (word) {
            "date" -> TimeFormat.parse(option ?: "YYYYMMDD")?.let(NamePart::Time)
            "time" -> TimeFormat.parse(option ?: "hhmmss")?.let(NamePart::Time)
            "number" -> if (option == null) NamePart.Number() else numberOf(option)
            "name" -> if (option == null) NamePart.OldName() else sliceOf(option)?.let(NamePart::OldName)
            else -> FileField.entries.find { it.word == word && option == null }?.let(NamePart::Field)
        }
    }

    private fun wordOf(token: String) = token.removeSurrounding("{", "}").substringBefore(':').trim().lowercase()

    private fun optionOf(token: String): String? =
        if (':' in token) token.removeSurrounding("{", "}").substringAfter(':').trim() else null

    private fun numberOf(option: String): NamePart.Number? = NumberOption.matchEntire(option)?.let { match ->
        val (first, step) = match.destructured
        NamePart.Number(first.toInt(), if (step.isEmpty()) 1 else step.toInt(), first.length).takeIf { it.step > 0 }
    }

    private fun sliceOf(option: String): Slice? = SliceOption.matchEntire(option)?.let { match ->
        val (first, last, fromEnd) = match.destructured
        val slice = if (fromEnd.isEmpty()) {
            Slice(first.toInt(), last.toIntOrNull())
        } else {
            Slice(fromEnd.toInt(), last = null, fromEnd = true)
        }
        slice.takeIf { it.first > 0 && (it.last ?: it.first) >= it.first }
    }

    private companion object {
        val Braces = charArrayOf('{', '}')

        /** "001" or "010+10": few enough digits that no batch can overflow. */
        val NumberOption = Regex("""(\d{1,9})(?:\+(\d{1,6}))?""")

        /** "5-8", "5-" or "-4". */
        val SliceOption = Regex("""(\d{1,3})-(\d{1,3})?|-(\d{1,3})""")
    }
}
