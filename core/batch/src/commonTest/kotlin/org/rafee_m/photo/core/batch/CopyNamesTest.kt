package org.rafee_m.photo.core.batch

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Names for copies: the originals stay, so what counts is what is in the folder the copies go to. */
class CopyNamesTest {
    private val target = "/sd/Pictures/Cleaned"

    private fun copies(
        files: List<RenameFile>,
        there: List<String> = emptyList(),
        rule: RenameRule = rule("{name}"),
        copyTo: (String) -> String = { target },
    ): Map<String, String> {
        val folder = copyTo(files.first().folder)
        return RenameBatch.forCopies(files, mapOf(folder to there), ::testClock, copyTo).plan(rule).items
            .associate { it.file.path to it.newName }
    }

    @Test
    fun photosOfSeveralFoldersWithOneNameAllGetACopy() {
        val files =
            listOf(photo("a.jpg", dir = "/sd/One"), photo("a.jpg", dir = "/sd/Two"), photo("b.jpg", dir = "/sd/Two"))
        assertEquals(
            mapOf("/sd/One/a.jpg" to "a.jpg", "/sd/Two/a.jpg" to "a_2.jpg", "/sd/Two/b.jpg" to "b.jpg"),
            copies(files),
        )
        assertEquals(
            mapOf("/sd/One/a.jpg" to "a_2.jpg", "/sd/Two/a.jpg" to "a_3.jpg", "/sd/Two/b.jpg" to "b.jpg"),
            copies(files, there = listOf("A.JPG")),
            "a copy from the last time",
        )
    }

    /** The copy of a JPEG must not look like the second half of a video that was there before. */
    @Test
    fun aFileThereWithTheSameNameAndAnotherTypeCounts() {
        assertEquals("a_2.jpg", copies(listOf(photo("a.jpg")), listOf("a.mp4")).values.single())
    }

    @Test
    fun besideTheOriginalsTheirOwnNamesAreTaken() {
        val files = listOf(photo("a.jpg"), photo("b.jpg"))
        val there = listOf("a.jpg", "b.jpg", "b.xmp")
        assertEquals(
            listOf("a_clean.jpg", "b_clean.jpg"),
            copies(files, there, rule("{name}_clean")) { it }.values.toList(),
        )
        assertEquals(listOf("a_2.jpg", "b_2.jpg"), copies(files, there) { it }.values.toList())
    }

    @Test
    fun numbersFollowTheOrderAndGoOnWhereTheLastBatchEnded() {
        val files = listOf(photo("late.jpg", at = 9), photo("early.jpg", at = 1, dir = "/sd/Other"))
        val named = copies(files, listOf("Photo_1.jpg", "Photo_2.jpg"), rule("Photo_{number}"))
        assertEquals(mapOf("/sd/Other/early.jpg" to "Photo_3.jpg", "$DIR/late.jpg" to "Photo_4.jpg"), named)
        val byFolder =
            rule("{folder} {number}").copy(restart = NumberRestart.FOLDER, order = RenameOrder(byFolder = true))
        assertEquals(setOf("DCIM 1.jpg", "Other 1.jpg"), copies(files, rule = byFolder).values.toSet())
    }

    /** A photo the pattern has no name for keeps its own, unless that is taken where the copy goes. */
    @Test
    fun aCopyThatKeepsItsNameFindsAFreeOneToo() {
        val files = listOf(photo("a.jpg", at = null), photo("a.jpg", at = null, dir = "/sd/Two"))
        val rule = rule("{date}").copy(noDate = NoDate.LEAVE_OUT)
        assertEquals(listOf("a_2.jpg", "a_3.jpg"), copies(files, listOf("a.jpg"), rule).values.sorted())
    }

    /** No two copies get one name, and none gets a name that is there, whatever the photos are called. */
    @Test
    fun randomBatchesNeverClash() {
        repeat(2_000) { seed ->
            val random = kotlin.random.Random(seed)
            val names = listOf("a.jpg", "A.jpg", "a_2.jpg", "b.png", "b.jpg", "ß.jpg", "ss.jpg", "20250220.jpg")
            val files =
                List(random.nextInt(1, 12)) { i ->
                    photo(names.random(random), at = i.takeIf { random.nextBoolean() }, dir = "/sd/$i")
                }
            val there = names.filter { random.nextBoolean() }
            val rule = rule(listOf("{name}", "{date}", "Trip {number}", "{name:9-}", "{camera}").random(random))
                .copy(noDate = NoDate.entries.random(random))
            val taken = there.mapTo(HashSet()) { oneFile(it) }
            copies(files, there, rule).values.forEach { assertTrue(taken.add(oneFile(it)), "seed $seed: $it twice") }
        }
    }
}
