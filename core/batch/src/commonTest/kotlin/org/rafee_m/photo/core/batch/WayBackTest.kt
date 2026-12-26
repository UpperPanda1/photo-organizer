package org.rafee_m.photo.core.batch

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.measureTime

/** Undoing a batch from wherever it got to, and telling after a killed app how far that was. */
class WayBackTest {
    private fun path(name: String) = "$DIR/$name"

    private fun step(from: String, to: String) = RenameStep(path(from), path(to))

    /** The way back after [done], where the files called [changed] are no longer the ones renamed. */
    private fun back(done: List<RenameStep>, storage: FakeStorage, changed: Set<String> = emptySet()) =
        changed.mapTo(HashSet(), ::path).let { edited ->
            wayBack(done, "t", { storage.holdsAFirstFile(it) && it !in edited }, storage::isTaken)
        }

    private val swap = listOf(
        step("a.jpg", "renaming-t-1.jpg"),
        step("b.jpg", "a.jpg"),
        step("renaming-t-1.jpg", "b.jpg"),
    )

    private fun swapped() = FakeStorage(listOf(path("a.jpg"), path("b.jpg"))).apply { swap.forEach(::run) }

    @Test
    fun aFinishedSwapGoesBack() {
        val storage = swapped()
        val back = back(swap, storage)
        back.steps.forEach(storage::run)
        assertEquals(mapOf(path("a.jpg") to path("a.jpg"), path("b.jpg") to path("b.jpg")), storage.places())
        assertEquals(emptyList(), back.left)
    }

    @Test
    fun filesDeletedSinceDoNotHoldUpTheOthers() {
        val storage = swapped().apply { delete(path("a.jpg")) } // the photo first called b
        val back = back(swap, storage)
        back.steps.forEach(storage::run)
        assertEquals(mapOf(path("a.jpg") to path("a.jpg")), storage.places())
        assertEquals(emptyList(), back.left, "nothing is left to mention: it is gone")
    }

    /** The photo edited since keeps its name, so the one that had this name before cannot have it back either. */
    @Test
    fun aFileChangedSinceStaysAndSoDoesTheOneWhoseNameItHas() {
        val back = back(swap, swapped(), changed = setOf("a.jpg"))
        assertEquals(emptyList(), back.steps)
        assertEquals(setOf(step("a.jpg", "b.jpg"), step("b.jpg", "a.jpg")), back.left.toSet())
    }

    @Test
    fun aFirstNameTakenByANewPhotoIsNotReplaced() {
        val done = listOf(step("IMG_1.jpg", "Trip 1.jpg"), step("IMG_2.jpg", "Trip 2.jpg"))
        val storage = FakeStorage(listOf(path("IMG_1.jpg"), path("IMG_2.jpg"))).apply { done.forEach(::run) }
        storage.add(path("img_1.JPG"))
        val back = back(done, storage)
        assertEquals(listOf(step("Trip 2.jpg", "IMG_2.jpg")), back.steps)
        assertEquals(listOf(step("Trip 1.jpg", "IMG_1.jpg")), back.left)
    }

    /** Stopped in the middle of a swap, and the photo's first name is gone: a number, but no temporary name. */
    @Test
    fun noFileIsLeftAtATemporaryName() {
        val storage = FakeStorage(listOf(path("a.jpg"), path("b.jpg"))).apply { run(swap.first()) }
        storage.add(path("a.jpg"))
        storage.add(path("a_2.jpg"))
        val back = back(swap.take(1), storage)
        assertEquals(listOf(step("renaming-t-1.jpg", "a_3.jpg")), back.steps)
        assertEquals(listOf(step("renaming-t-1.jpg", "a.jpg")), back.left)
    }

    /** From every point of a batch; and again from every point of the way back itself. */
    @Test
    fun everyInterruptedBatchCanBeUndone() = randomBatches { random, storage, steps ->
        val start = storage.places()
        val done = steps.take(random.nextInt(steps.size + 1)).toMutableList()
        done.forEach(storage::run)
        repeat(3) { round ->
            val back = back(done, storage)
            assertEquals(emptyList(), back.left)
            val part = if (round == 2) back.steps else back.steps.take(random.nextInt(back.steps.size + 1))
            part.forEach(storage::run)
            done += part
        }
        assertEquals(start, storage.places())
    }

    /** Other apps delete, change and add files in between: nothing is replaced, nothing keeps a temporary name. */
    @Test
    fun undoingNeverLosesAFileWhateverHappenedSince() = randomBatches { random, storage, steps ->
        val done = steps.take(random.nextInt(steps.size + 1))
        val names = storage.places().values.toList()
        done.forEach(storage::run)
        repeat(random.nextInt(3)) { storage.places().values.randomOrNull(random)?.let(storage::delete) }
        repeat(random.nextInt(3)) { names.random(random).let { if (!storage.isTaken(it)) storage.add(it) } }
        val here = storage.places().values.toList()
        val changed = here.filter { random.nextInt(5) == 0 }.map { it.substringAfterLast('/') }.toSet()
        val before = storage.places()

        val back = back(done, storage, changed)
        back.steps.forEach(storage::run)

        val after = storage.places()
        assertEquals(before.keys, after.keys)
        assertTrue(after.values.none { "renaming-" in it }, "$after")
        val firstNames = whereFilesAre(done).associate { it.to to it.from }
        val left = back.left.map { it.from }.toSet()
        before.forEach { (file, was) ->
            if (was !in left) assertEquals(firstNames[was] ?: was, after[file])
        }
    }

    /** The app was killed: only an earlier count was saved. What is on the storage says how far it got. */
    @Test
    fun howFarABatchGotIsReadFromTheStorage() = randomBatches { random, storage, steps ->
        val saved = random.nextInt(steps.size + 1)
        val reached = random.nextInt(saved, steps.size + 1)
        val files = FileTrail(storage.places().keys, steps)
        steps.take(reached).forEach(storage::run)

        val found = stepsDone(steps, saved) { path, index -> storage.contentAt(path) == files.of(index) }

        // A change of letter case looks the same before and after: it is done once more, which harms nothing.
        assertTrue(found == reached || (found < reached && isLetterCaseChange(steps, found)), "$found of $reached")
        steps.drop(found).forEach { storage.run(it, anySpelling = true) }
        val straight = FakeStorage(files.first).apply { steps.forEach(::run) }
        assertEquals(straight.places(), storage.places())
    }

    /** After a whole swap both names exist again, as before it: which photo has which tells. */
    @Test
    fun aSwapIsFoundAtEveryPoint() {
        val files = listOf("a.jpg", "b.jpg", "a.jpg").map(::path)
        for (reached in 0..swap.size) {
            val storage = FakeStorage(files.distinct()).apply { swap.take(reached).forEach(::run) }
            for (saved in 0..reached) {
                val found = stepsDone(swap, saved) { path, index -> storage.contentAt(path) == files[index] }
                assertEquals(reached, found, "saved $saved")
            }
        }
    }

    /**
     * A burst of raw files: equal sizes, one second. Which name is in use still tells how far it got, except that a
     * whole swap of two such photos, none of it saved, looks like one not begun.
     */
    @Test
    fun photosThatLookAlikeAreFoundByTheNamesInUse() {
        fun found(steps: List<RenameStep>, saved: Int, reached: Int): Int {
            val storage = FakeStorage(whereFilesAre(steps).map { it.from })
            steps.take(reached).forEach(storage::run)
            return stepsDone(steps, saved) { path, _ -> storage.isTaken(path) }
        }
        val chain = listOf(step("c.jpg", "d.jpg"), step("b.jpg", "c.jpg"), step("a.jpg", "b.jpg"))
        val points = (0..3).flatMap { reached -> (0..reached).map { saved -> saved to reached } }
        assertEquals(points.map { it.second }, points.map { (saved, reached) -> found(chain, saved, reached) })
        val partOfSwap = points - (0 to 3)
        assertEquals(partOfSwap.map { it.second }, partOfSwap.map { (saved, reached) -> found(swap, saved, reached) })
    }

    /** Done, not done and half done; the photo after it tells the first two apart. */
    @Test
    fun aChangeOfLetterCaseIsJudgedByWhatCameAfterIt() {
        val steps = listOf(step("A.jpg", "renaming-t-1.jpg"), step("renaming-t-1.jpg", "a.jpg"), step("b.jpg", "c.jpg"))
        fun found(reached: Int): Int {
            val storage = FakeStorage(listOf(path("A.jpg"), path("b.jpg"))).apply { steps.take(reached).forEach(::run) }
            val files = listOf("A.jpg", "A.jpg", "b.jpg").map(::path)
            return stepsDone(steps, 0) { path, index -> storage.contentAt(path) == files[index] }
        }
        assertEquals(listOf(0, 1, 0, 3), (0..3).map(::found))
    }

    @Test
    fun aFileThatIsNowhereWasNotRenamed() {
        val steps = listOf(step("a.jpg", "x.jpg"), step("b.jpg", "y.jpg"))
        assertEquals(0, stepsDone(steps, 0) { _, _ -> false }, "a card taken out: nothing is there")
        assertEquals(1, stepsDone(steps, 0) { path, index -> index == 0 && path == path("x.jpg") })
    }

    /** The photo at the end of a long chain stays, and with it, one after the other, all of them. */
    @Test
    fun aLongChainIsWorkedOutQuickly() {
        val count = 20_000
        val done = (count downTo 1).map { step("$it.jpg", "${it + 1}.jpg") }
        val storage = FakeStorage((1..count).map { path("$it.jpg") }).apply { done.forEach(::run) }
        val took = measureTime {
            assertEquals(count, back(done, storage).steps.size)
            assertEquals(count, back(done, storage, changed = setOf("2.jpg")).left.size)
        }
        println("way back, one chain of $count: $took")
        assertTrue(took.inWholeMilliseconds < 5_000, "$took")
    }

    /** Step [at] and the one after it only change how a name is written, to one that storage takes for the same. */
    private fun isLetterCaseChange(steps: List<RenameStep>, at: Int) =
        steps.getOrNull(at + 1)?.takeIf { it.from == steps[at].to }?.let { oneFile(it.to) } == oneFile(steps[at].from)

    private fun randomBatches(check: (Random, FakeStorage, List<RenameStep>) -> Unit) = repeat(ROUNDS) { seed ->
        val random = Random(seed)
        val case = RandomCase(random)
        val batch = batch(case.files, case.others)
        try {
            check(random, FakeStorage(case.paths), batch.steps(batch.plan(case.rule), "t"))
        } catch (@Suppress("TooGenericExceptionCaught") failure: Throwable) {
            throw AssertionError("seed $seed: ${case.rule}\n${case.paths}", failure)
        }
    }

    private companion object {
        const val ROUNDS = 6_000
    }
}
