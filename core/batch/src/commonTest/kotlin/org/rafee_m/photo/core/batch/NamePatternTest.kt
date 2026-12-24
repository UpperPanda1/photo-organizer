package org.rafee_m.photo.core.batch

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class NamePatternTest {
    private val file = photo("IMG_1234.jpg").copy(
        takenTime = PhotoTime(2025, 2, 7, 4, 5, 6, 78),
        width = 4032,
        height = 3024,
        camera = "Pixel 9",
    )

    private fun name(text: String, of: RenameFile = file, others: RenameRule.() -> RenameRule = { this }) =
        names(rule(text).others(), listOf(of)).single()

    private fun problem(text: String) = assertIs<PatternResult.Invalid>(NamePattern.parse(text), text)
        .let { Triple(it.problem, it.start, it.end) }

    @Test
    fun wordsBecomeTheFilesValues() {
        assertEquals("20250207_040506.jpg", name("{date}_{time}"))
        assertEquals("IMG_1234.jpg", name("{name}"))
        assertEquals("Trip IMG_1234 DCIM.jpg", name("Trip {name} {folder}"))
        assertEquals("Pixel 9 4032x3024.jpg", name("{camera} {width}x{height}"))
        assertEquals("IMG_1.jpg", name("{type}_{number}"))
        assertEquals("VID_1.mp4", name("{type}_{number}", photo("a.mp4")))
        assertEquals("20250207.jpg", name("{ DATE }"), "spaces and capitals in the braces do not matter")
    }

    @Test
    fun datesAreWrittenAsShown() {
        assertEquals("2025-02-07 04.05.06.jpg", name("{date:YYYY-MM-DD} {time:hh.mm.ss}"))
        assertEquals("07 Feb 25.jpg", name("{date:DD MMM YY}"))
        assertEquals("February 2025.jpg", name("{date:MMMM YYYY}"))
        assertEquals("20250207_040506078.jpg", name("{date:YYYYMMDD_hhmmssfff}"), "Pixel's own names")
        assertEquals("05-02.jpg", name("{date:mm-MM}"), "small m is the minute")
    }

    /** For showing what a choice looks like. */
    @Test
    fun aDateFormatCanBeTriedOnATime() {
        val time = PhotoTime(2025, 2, 20, 14, 15, 3)
        assertEquals("20 February 2025", TimeFormat.parse("DD MMMM YYYY")?.write(time))
        assertEquals(null, TimeFormat.parse("DD/MM"))
    }

    @Test
    fun theFirstNumberIsWrittenAsItShouldLook() {
        val three = listOf(photo("a.jpg", 1), photo("b.jpg", 2), photo("c.jpg", 3))
        assertEquals(listOf("1.jpg", "2.jpg", "3.jpg"), names(rule("{number}"), three))
        assertEquals(listOf("001.jpg", "002.jpg", "003.jpg"), names(rule("{number:001}"), three))
        assertEquals(listOf("010.jpg", "020.jpg", "030.jpg"), names(rule("{number:010+10}"), three))
        assertEquals(listOf("0.jpg", "1.jpg", "2.jpg"), names(rule("{number:0}"), three))
        assertEquals(listOf("9 1.jpg", "10 2.jpg", "11 3.jpg"), names(rule("{number:9} {number:1}"), three))
    }

    @Test
    fun partsOfTheOldName() {
        assertEquals("1234.jpg", name("{name:5-8}"))
        assertEquals("1234.jpg", name("{name:5-}"))
        assertEquals("Trip 234.jpg", name("Trip {name:-3}"))
        assertEquals("IMG_1234.jpg", name("{name:-99}"), "more than there is: all of it")
        assertEquals("x.jpg", name("x{name:5-}", photo("ab.jpg")), "shorter than that: nothing of it")
        assertEquals("x.jpg", name("x{name:5-8}", photo("ab.jpg")))
        assertEquals("🌊b.jpg", name("{name:2-3}", photo("a🌊bc.jpg")), "an emoji is one character")
    }

    @Test
    fun findAndReplaceWorksOnTheOldNameOnly() {
        val change = listOf(Replacement("img_", "", ignoreCase = true), Replacement("1", "I"))
        assertEquals("IMG_I234.jpg", name("IMG_{name}") { copy(replacements = change) })
        assertEquals("IMG_1234.jpg", name("{name}") { copy(replacements = listOf(Replacement("", "x"))) })
        assertEquals("$1.jpg", name("{name}") { copy(replacements = listOf(Replacement("IMG_1234", "$1"))) })
    }

    @Test
    fun aNameThatLooksLikeAPatternIsPlainText() {
        assertEquals("a {date} {number}.jpg", name("a {name}", photo("{date} {number}.jpg")))
    }

    @Test
    fun letterCaseChangesTheWholeNameButNotTheType() {
        val file = photo("Beach DAY-one.JPG")
        assertEquals("my beach day-one.JPG", name("My {name}", file) { copy(letterCase = LetterCase.LOWER) })
        assertEquals("MY BEACH DAY-ONE.JPG", name("My {name}", file) { copy(letterCase = LetterCase.UPPER) })
        assertEquals("My Beach Day-One.JPG", name("my {name}", file) { copy(letterCase = LetterCase.WORDS) })
        assertEquals("Mum's Trip.jpg", name("mum's trip") { copy(letterCase = LetterCase.WORDS) })
        assertEquals("Beach DAY-one.jpg", name("{name}", file) { copy(lowercaseExtension = true) })
    }

    @Test
    fun aMissingValueTakesOneSeparatorWithIt() {
        val unknown = photo("a.jpg")
        val plan = batch(listOf(unknown)).plan(rule("Trip_{camera}_{number}"))
        assertEquals("Trip_1.jpg", plan.items.single().newName)
        assertEquals(setOf(RenameNote.VALUE_MISSING), plan.items.single().notes)
        assertEquals("Trip.jpg", name("{camera} Trip", unknown))
        assertEquals("a-b.jpg", name("a-{camera}-b", unknown))
    }

    @Test
    fun problemsSayWhatAndWhere() {
        assertEquals(Triple(PatternProblem.EMPTY, 0, 2), problem("  "))
        assertEquals(Triple(PatternProblem.FORBIDDEN_CHARACTER, 4, 5), problem("Trip/{number}"))
        assertEquals(Triple(PatternProblem.UNPAIRED_BRACE, 2, 9), problem("a {number"))
        assertEquals(Triple(PatternProblem.UNPAIRED_BRACE, 0, 3), problem("{a {date}"))
        assertEquals(Triple(PatternProblem.UNPAIRED_BRACE, 1, 2), problem("a}"))
        assertEquals(Triple(PatternProblem.UNPAIRED_BRACE, 4, 5), problem("Trip{"))
        assertEquals(Triple(PatternProblem.UNKNOWN_WORD, 2, 9), problem("a {datum}"))
        assertEquals(Triple(PatternProblem.UNKNOWN_WORD, 0, 2), problem("{}"))
        assertEquals(Triple(PatternProblem.UNKNOWN_WORD, 0, 9), problem("{what:05}"))
        listOf(
            "{number:}", "{number:a}", "{number:1+0}", "{number:1234567890}", "{number:-1}",
            "{date:}", "{date:YYY}", "{date:-}", "{date:hh:mm}", "{date:DD/MM}",
            "{name:0-3}", "{name:5-2}", "{name:-0}", "{name:-}", "{camera:1}",
        ).forEach { assertEquals(Triple(PatternProblem.BAD_OPTION, 0, it.length), problem(it), it) }
    }

    @Test
    fun aPatternSaysWhatItNeeds() {
        assertTrue(pattern("{time}").usesDate && !pattern("{name}").usesDate)
        assertTrue(pattern("a{number}").usesNumber && !pattern("number").usesNumber)
        assertTrue(pattern("{camera}").usesCamera && !pattern("{type}").usesCamera)
        assertEquals(pattern("{date}"), pattern(pattern("{date}").text))
        assertNotEquals(pattern("{date}"), pattern("{time}"))
    }
}
