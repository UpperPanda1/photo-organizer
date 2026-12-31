package org.rafee_m.photo.core.batch

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.measureTime

class RenameStepsTest {
    private fun steps(files: List<RenameFile>, rule: RenameRule, others: List<String> = emptyList()) =
        batch(files, others).let { it.steps(it.plan(rule), "t") }

    private fun step(from: String, to: String) = RenameStep("$DIR/$from", "$DIR/$to")

    @Test
    fun aChainStartsAtItsFreeEnd() {
        val files = listOf(photo("1.jpg", 1), photo("2.jpg", 2), photo("3.jpg", 3))
        assertEquals(
            listOf(step("3.jpg", "4.jpg"), step("2.jpg", "3.jpg"), step("1.jpg", "2.jpg")),
            steps(files, rule("{number:2}")),
        )
    }

    @Test
    fun aSwapGoesThroughATemporaryNameThatIsFree() {
        val files = listOf(photo("2.jpg", 1), photo("1.jpg", 2))
        assertEquals(
            listOf(step("2.jpg", "renaming-t-1-1.jpg"), step("1.jpg", "2.jpg"), step("renaming-t-1-1.jpg", "1.jpg")),
            steps(files, rule("{number}"), listOf("renaming-t-1.jpg")),
        )
    }

    @Test
    fun aChangeOfLetterCaseOnlyGoesThroughATemporaryName() {
        val lower = rule("{name}").copy(letterCase = LetterCase.LOWER)
        assertEquals(
            listOf(step("IMG.jpg", "renaming-t-1.jpg"), step("renaming-t-1.jpg", "img.jpg")),
            steps(listOf(photo("IMG.jpg")), lower),
        )
    }

    /**
     * To shared storage "Straße" and "STRASSE" are one file too, and so are both ways to write "é". Taken for two, the
     * file itself seemed to be in the way of its new name, and the rename never began.
     */
    @Test
    fun namesThatStorageTakesForOneGoThroughATemporaryNameToo() {
        val upper = rule("{name}").copy(letterCase = LetterCase.UPPER)
        assertEquals(
            listOf(step("Straße.jpg", "renaming-t-1.jpg"), step("renaming-t-1.jpg", "STRASSE.jpg")),
            steps(listOf(photo("Straße.jpg")), upper),
        )
        val composed = "Caf\u00E9.jpg"
        val inParts = "Cafe\u0301.jpg"
        assertEquals(listOf("Caf\u00E9_2.jpg"), names(rule("Caf\u00E9"), listOf(photo("a.jpg")), listOf(inParts)))
        assertEquals(nameKey(composed), nameKey(inParts))
    }

    /** Names are compared whole and in parts: a letter must not depend on what comes after it (the final sigma). */
    @Test
    fun aNameIsTheSameWithAndWithoutItsEnding() {
        assertEquals(nameKey("ΟΔΟΣ") + ".jpg", nameKey("ΟΔΟΣ.jpg"))
        assertEquals(nameKey("οδος"), nameKey("ΟΔΟΣ"))
        assertNotEquals(nameKey("ışık"), nameKey("işik"), "a dotless i is a letter of its own")
    }

    @Test
    fun nothingToChangeTakesNoSteps() = assertEquals(emptyList(), steps(listOf(photo("a.jpg")), rule("{name}")))

    /**
     * Thousands of random folders and rules, with names chosen to collide. Whatever comes out: no file is replaced or
     * lost, everything ends where the plan said, going back restores the start, and renaming again changes nothing.
     */
    @Test
    fun noBatchEverLosesAFile() {
        repeat(ROUNDS) { seed ->
            val case = RandomCase(Random(seed))
            try {
                case.check()
            } catch (@Suppress("TooGenericExceptionCaught") failure: Throwable) {
                val files = "${case.files.map { it.path }}\n${case.others}\nleft out: ${case.leftOut}"
                throw AssertionError("seed $seed: ${case.rule}\n$files", failure)
            }
        }
    }

    /** Worst cases for the search of a free name, large: the time must grow with the photos, not with their square. */
    @Test
    fun largeBatchesArePlannedQuickly() {
        val count = 20_000
        val files = (1..count).map { photo("IMG_$it.jpg", at = it * 300) }
        val batch = batch(files, (1..count).map { "Trip $it.mp4" })
        val rules = mapOf(
            "all the same name" to rule("Trip"),
            "every number in use" to rule("Trip {number:1}"),
            "restart without the day in the name" to rule("x{number}").copy(restart = NumberRestart.DAY),
            "date" to rule("{date}_{time}"),
        )
        rules.values.forEach(batch::plan) // the first run also loads and compiles the code
        rules.forEach { (what, rule) ->
            val took = measureTime { assertEquals(count, batch.plan(rule).items.size) }
            println("rename plan, $count photos, $what: $took")
            assertTrue(took.inWholeMilliseconds < 5_000, "$what took $took")
        }
        val shift = batch((1..count).map { photo("$it.jpg", at = it) })
        val took = measureTime { assertEquals(count, shift.steps(shift.plan(rule("{number:2}")), "t").size) }
        println("rename steps, one chain of $count: $took")
        assertTrue(took.inWholeMilliseconds < 5_000, "steps took $took")
    }

    private companion object {
        const val ROUNDS = 6_000
    }
}
