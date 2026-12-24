package org.rafee_m.photo.core.batch

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** What typing, a tapped word and a changed option do to a pattern. `|` marks the cursor. */
class PatternEditingTest {
    private fun String.edit() = PatternEdit(replace("|", ""), indexOf('|'))

    private fun PatternEdit.marked() = text.substring(0, cursor) + "|" + text.substring(cursor)

    private fun words(text: String) = patternWords(text).map { Triple(it.start, it.word, it.option) }

    @Test
    fun wordsAreFoundWithTheirPlaceAndOption() {
        assertEquals(
            listOf(Triple(5, "date", "YYYY-MM"), Triple(20, "number", null)),
            words("Trip {date:YYYY-MM} {number}"),
        )
        assertEquals(20, patternWords("Trip {date:YYYY-MM} {number}").first().let { it.end + 1 })
    }

    /** The field is coloured while it is typed in: what is wrong is no word, and the rest still is. */
    @Test
    fun aHalfTypedPatternStillHasItsSoundWords() {
        assertEquals(listOf(Triple(6, "date", null)), words("{num a{date}"))
        assertEquals(listOf(Triple(0, "date", null)), words("{date}{numb"))
        assertEquals(emptyList(), words("{datum} {} {number:x}"))
        assertEquals(listOf(Triple(4, "name", null)), words("a/b {name}"), "a sign that is not allowed")
    }

    @Test
    fun aTappedWordGoesWhereTheCursorIs() {
        fun insert(at: String, word: String) =
            at.edit().let { insertWord(it.text, it.cursor, it.cursor, word).marked() }

        assertEquals("{number}|", insert("|", "number"))
        assertEquals("Trip {number}| end", insert("Trip | end", "number"))
        assertEquals("{date}_{time}|", insert("{date}|", "time"), "two words are kept apart")
        assertEquals("{date}|_{time}", insert("|{time}", "date"))
        assertEquals("{date}_{number}|_{time}", insert("{da|te}{time}", "number"), "never into a word")
    }

    @Test
    fun aTappedWordReplacesWhatIsSelected() {
        assertEquals("{name}|_1", insertWord("Trip_1", 0, 4, "name").marked())
        assertEquals("a{name}|b", insertWord("a{date}b", 3, 5, "name").marked(), "a word goes whole")
    }

    @Test
    fun deletingIntoAWordRemovesItWhole() {
        fun after(before: String, after: String) = withoutBrokenWord(before.edit().text, after.edit())?.marked()

        assertEquals("a|b", after("a{date}|b", "a{date|b"), "backspace after it")
        assertEquals("a|b", after("a|{date}b", "a|date}b"), "delete before it")
        assertEquals("{date}|", after("{date}{time}|", "{date}{time|"), "only the one that was cut")
        assertNull(after("{date:YY}|", "{date:Y|}"), "an option can be edited")
        assertNull(after("ab|", "a|"))
        assertNull(after("a}|", "a|"), "a brace of no word")
        assertNull(after("{date|", "{date}|"), "typed, not deleted")
        assertNull(after("{date}|", "|"), "a longer cut is meant as it is")
    }

    @Test
    fun anOptionChangesInItsPlace() {
        val text = "{date} {number:01} {date:YY}"
        val (date, number, year) = patternWords(text)
        assertEquals("{date:YYYY-MM} {number:01} {date:YY}", withOption(text, date, "YYYY-MM"))
        assertEquals("{date} {number} {date:YY}", withOption(text, number, null))
        assertEquals("{date} {number:01} {date:DD}", withOption(text, year, "DD"))
    }

    /** Whatever is typed and tapped, nothing crashes and a sound pattern stays sound after a tapped word. */
    @Test
    fun randomEditingNeverBreaksAPattern() {
        val pieces = listOf("{date}", "{number:001}", "{name:-4}", "a", "_", "}", "{", "é", "😀", "/", "{x}", "{date:")
        repeat(20_000) { seed ->
            val random = Random(seed)
            val text = List(random.nextInt(6)) { pieces.random(random) }.joinToString("")
            val wasSound = text.isEmpty() || NamePattern.parse(text) is PatternResult.Valid
            val from = random.nextInt(text.length + 1)
            val to = random.nextInt(from, text.length + 1)
            val edit = insertWord(text, from, to, "folder")
            assertEquals("{folder}", edit.text.substring(edit.cursor - "{folder}".length, edit.cursor))
            if (wasSound) assertIs<PatternResult.Valid>(NamePattern.parse(edit.text), "$text $from $to ${edit.text}")
            patternWords(text).forEach { word ->
                assertIs<PatternResult.Valid>(NamePattern.parse(text.substring(word.start, word.end)))
            }
        }
    }
}
