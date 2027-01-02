package org.rafee_m.photo

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.LetterCase
import org.rafee_m.photo.core.batch.RenameBatch
import org.rafee_m.photo.core.batch.RenameRule
import org.rafee_m.photo.core.data.BatchRenamer
import org.rafee_m.photo.core.data.RenameFailure
import org.rafee_m.photo.core.data.RenameOutcome
import org.rafee_m.photo.core.data.Stores
import org.rafee_m.photo.core.data.openStores
import java.io.File

/** Renaming real files: finished, stopped anywhere, cut off, continued and undone; nothing replaced, nothing lost. */
@RunWith(AndroidJUnit4::class)
class BatchRenamerTest {
    @get:Rule
    val temp = TemporaryFolder()

    private lateinit var stores: Stores
    private lateinit var folder: RenameFolder
    private lateinit var files: WatchedRenameFiles
    private lateinit var renamer: BatchRenamer

    @Before
    fun setUp() {
        stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
        folder = RenameFolder(temp.newFolder("DCIM"))
        files = WatchedRenameFiles()
        renamer = BatchRenamer(stores.renames, files)
    }

    private val done = RenameOutcome.Finished(emptyList())
    private val number = RenameFolder.rule("{number}")

    private fun start(batch: RenameBatch, rule: RenameRule = number) =
        runBlocking { renamer.start(batch, batch.plan(rule)) }

    private fun resume() = runBlocking { renamer.resume() }

    private fun undo() = runBlocking { renamer.undo() }

    private fun last() = runBlocking { renamer.last.first() }

    /** 1 and 2 swap names, 3 goes to the end of a chain, "IMG" only changes its letter case, an XMP file follows. */
    private fun mixedFolder(): Pair<RenameBatch, RenameRule> {
        listOf("2.jpg", "1.jpg", "1.xmp", "4.jpg", "3.jpg", "5.JPG", "other.jpg").forEachIndexed { i, name ->
            folder.add(name, modified = RenameFolder.MODIFIED + i * 2_000)
        }
        return folder.batch("2.jpg", "1.jpg", "4.jpg", "5.JPG", "3.jpg") to number.copy(lowercaseExtension = true)
    }

    private val mixedAfter = mapOf(
        "1.jpg" to "photo first called 2.jpg",
        "2.jpg" to "photo first called 1.jpg",
        "2.xmp" to "photo first called 1.xmp",
        "3.jpg" to "photo first called 4.jpg",
        "4.jpg" to "photo first called 5.JPG",
        "5.jpg" to "photo first called 3.jpg",
        "other.jpg" to "photo first called other.jpg",
    )

    @Test
    fun aBatchIsCarriedOutAndUndone() {
        val (batch, rule) = mixedFolder()
        val before = folder.contents()

        assertEquals(done, start(batch, rule))
        assertEquals(mixedAfter, folder.contents())
        assertEquals("the photos, not their followers", 5, last()!!.photos)
        assertTrue(last()!!.isFinished)

        assertEquals(done, undo())
        assertEquals(before, folder.contents())
        assertNull("nothing left to undo", last())
    }

    @Test
    fun theDateChangedStaysAndGalleriesAreToldOnce() {
        folder.add("a.jpg")
        folder.add("b.jpg")
        start(folder.batch("a.jpg", "b.jpg"), RenameFolder.rule("Trip {number}"))
        assertEquals(RenameFolder.MODIFIED, File(folder.path("Trip 1.jpg")).lastModified())
        val expected = listOf("a.jpg", "b.jpg", "Trip 1.jpg", "Trip 2.jpg").map(folder::path)
        assertEquals(expected.sorted(), files.announced.sorted())
    }

    @Test
    fun progressCountsEveryStep() {
        folder.add("a.jpg")
        folder.add("b.jpg")
        val batch = folder.batch("a.jpg", "b.jpg")
        val seen = mutableListOf<Pair<Int, Int>>()
        runBlocking { renamer.start(batch, batch.plan(number)) { at, of -> seen += at to of } }
        assertEquals(listOf(1 to 2, 2 to 2), seen)
    }

    /**
     * The app is killed: the journal knows of some steps, the storage already has some more. For every such pair,
     * going on ends as if nothing had happened, and undoing brings the start back.
     */
    @Test
    fun whereverABatchIsCutOffItCanBeFinishedOrUndone() {
        val (batch, rule) = mixedFolder()
        val before = folder.contents()
        val total = batch.steps(batch.plan(rule), "x").size
        val points = (0 until total).flatMap { stopped -> (0..total - stopped).map { more -> stopped to more } }
        for ((stopped, more) in points) {
            cutOff(batch, rule, stopped, more)
            assertEquals("$stopped saved, $more more", done, resume())
            assertEquals("$stopped saved, $more more", mixedAfter, folder.contents())
            undo()

            cutOff(batch, rule, stopped, more)
            assertEquals("$stopped saved, $more more", done, undo())
            assertEquals("$stopped saved, $more more", before, folder.contents())
        }
    }

    private fun cutOff(batch: RenameBatch, rule: RenameRule, stopped: Int, more: Int) {
        if (stopped == 0) {
            renamer = killedBeforeTheFirstRename(stores.renames, files, batch, rule)
        } else {
            files.allowed = stopped
            val outcome = start(batch, rule)
            assertTrue("$outcome", outcome is RenameOutcome.Stopped)
        }
        batch.steps(batch.plan(rule), last()!!.tag).drop(stopped).take(more)
            .forEach { check(File(it.from).renameTo(File(it.to))) }
        files.allowed = Int.MAX_VALUE
    }

    /** A killed app told nobody: whoever goes on, in either direction, tells of the renames before too. */
    @Test
    fun galleriesHearOfRenamesFromBeforeTheCutOff() {
        val names = listOf("a.jpg", "b.jpg", "c.jpg").onEach { folder.add(it) }.toTypedArray()
        cutOff(folder.batch(*names), number, stopped = 1, more = 1)
        files.announced.clear()
        resume()
        val all = (names.toList() + listOf("1.jpg", "2.jpg", "3.jpg")).map(folder::path).toSet()
        assertEquals(all, files.announced.toSet())

        undo()
        cutOff(folder.batch(*names), number, stopped = 1, more = 1)
        files.announced.clear()
        undo()
        assertEquals(all - setOf("c.jpg", "3.jpg").map(folder::path).toSet(), files.announced.toSet())
    }

    /** Undo itself can be cut off, any number of times: "Continue" goes on with undoing, never forward again. */
    /** A full phone: the renames are on the storage whether or not the journal could be brought up to date. */
    @Test
    fun galleriesHearOfRenamesAlsoWhenTheJournalCannotBeWritten() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val onDisk = openStores(context)
        renamer = BatchRenamer(onDisk.renames, files)
        folder.add("a.jpg")
        files.beforeRename = {
            SQLiteDatabase.openDatabase(context.getDatabasePath("photo.db").path, null, SQLiteDatabase.OPEN_READWRITE)
                .use { it.execSQL("DROP TABLE rename_batch") }
        }

        assertThrows(SQLiteException::class.java) { start(folder.batch("a.jpg"), RenameFolder.rule("Trip")) }

        assertEquals(listOf("a.jpg", "Trip.jpg").map(folder::path), files.announced)
    }

    @Test
    fun anUndoThatIsCutOffGoesOnUndoing() {
        val (batch, rule) = mixedFolder()
        val before = folder.contents()
        start(batch, rule)
        for (allowed in listOf(2, 0, 1, 3)) {
            files.allowed = allowed
            assertTrue(resume().let { if (last()!!.undoing) it else undo() } is RenameOutcome.Stopped)
            assertTrue(last()!!.undoing)
        }
        files.allowed = Int.MAX_VALUE
        assertEquals(done, resume())
        assertEquals(before, folder.contents())
        assertNull(last())
    }

    /** Stop, as the button does it: what is done is saved, and it can go on. */
    @Test
    fun stoppingKeepsWhatIsDone() {
        val names = (1..5).map { "p$it.jpg" }.onEach { folder.add(it) }.toTypedArray()
        val batch = folder.batch(*names)
        val outcome = runBlocking {
            // Begins with await: on a busy machine it was past the third file before anybody watched.
            val running = async(Dispatchers.Default, CoroutineStart.LAZY) { renamer.start(batch, batch.plan(number)) }
            var renames = 0
            files.beforeRename = { if (++renames == 3) running.cancel() }
            runCatching { running.await() }.exceptionOrNull()
        }
        assertTrue("$outcome", outcome is CancellationException)
        assertEquals(3 to 5, last()!!.let { it.done to it.total })
        assertEquals(setOf("1.jpg", "2.jpg", "3.jpg", "p4.jpg", "p5.jpg"), folder.contents().keys)

        assertEquals(done, resume())
        assertEquals((1..5).map { "$it.jpg" }.toSet(), folder.contents().keys)
    }

    // What changed since the preview, or meanwhile

    @Test
    fun nothingIsRenamedWhenThePreviewIsOutdated() {
        listOf("a.jpg", "b.jpg", "c.jpg", "d.jpg").forEach { folder.add(it) }
        val batch = folder.batch("a.jpg", "b.jpg", "c.jpg", "d.jpg")
        folder.add("a.jpg", "edited since")
        check(File(folder.path("b.jpg")).delete())
        folder.add("3.jpg", "a new file")
        val before = folder.contents()

        val outcome = start(batch) as RenameOutcome.Outdated

        assertEquals(setOf("a.jpg", "b.jpg", "3.jpg").map(folder::path).toSet(), outcome.paths.toSet())
        assertEquals(before, folder.contents())
        assertNull(last())
    }

    /** A new file takes a name while the batch runs: it is not replaced, and the batch can be undone. */
    @Test
    fun aNameTakenMeanwhileStopsTheBatch() {
        folder.add("a.jpg")
        folder.add("b.jpg")
        var renames = 0
        files.beforeRename = { if (++renames == 1) folder.add("2.jpg", "a new file") }

        val outcome = start(folder.batch("a.jpg", "b.jpg"))

        assertEquals(RenameOutcome.Stopped(folder.path("b.jpg"), RenameFailure.NAME_TAKEN), outcome)
        assertEquals("a new file", folder.contents()["2.jpg"])
        assertEquals(done, undo())
        assertEquals(setOf("a.jpg", "b.jpg", "2.jpg"), folder.contents().keys)
    }

    @Test
    fun aFileChangedOrGoneMeanwhileStopsTheBatch() {
        listOf("a.jpg", "b.jpg", "c.jpg").forEach { folder.add(it) }
        var renames = 0
        files.beforeRename = { if (++renames == 1) folder.add("b.jpg", "edited meanwhile") }
        val batch = folder.batch("a.jpg", "b.jpg", "c.jpg")
        assertEquals(RenameOutcome.Stopped(folder.path("b.jpg"), RenameFailure.CHANGED), start(batch))
        check(File(folder.path("b.jpg")).delete())
        assertEquals(RenameOutcome.Stopped(folder.path("b.jpg"), RenameFailure.MISSING), resume())
        assertEquals(done, undo())
        assertEquals(setOf("a.jpg", "c.jpg"), folder.contents().keys)
    }

    @Test
    fun aRefusedRenameStopsTheBatch() {
        folder.add("a.jpg")
        files.allowed = 0
        assertEquals(
            RenameOutcome.Stopped(folder.path("a.jpg"), RenameFailure.NOT_ALLOWED),
            start(folder.batch("a.jpg")),
        )
    }

    /** It was kept as half done, which it is not, and had cost the way back of the rename before. */
    @Test
    fun aBatchRefusedAtItsFirstFileLeavesTheOneBeforeToUndo() {
        folder.add("a.jpg")
        folder.add("b.jpg")
        start(folder.batch("a.jpg", "b.jpg"))
        val before = last()
        files.allowed = 0

        val outcome = start(folder.batch("1.jpg", "2.jpg"), RenameFolder.rule("Trip {number}"))

        assertEquals(RenameOutcome.Stopped(folder.path("1.jpg"), RenameFailure.NOT_ALLOWED), outcome)
        assertEquals(before, last())
        files.allowed = Int.MAX_VALUE
        assertEquals(done, start(folder.batch("1.jpg", "2.jpg"), RenameFolder.rule("Trip {number}")))
        assertEquals(done, undo())
        assertNull("only the last rename can be undone", last())
        assertEquals(setOf("1.jpg", "2.jpg"), folder.contents().keys)
    }

    /** Killed before the first save, then undone: the record before it goes only once a file was renamed. */
    @Test
    fun aBatchKilledEarlyIsTheOneToGoOnWith() {
        folder.add("a.jpg")
        folder.add("b.jpg")
        start(folder.batch("a.jpg", "b.jpg"))
        val before = last()
        val again = folder.batch("1.jpg", "2.jpg") to RenameFolder.rule("Trip {number}")

        cutOff(again.first, again.second, stopped = 0, more = 1)
        assertFalse(last()!!.isFinished)
        assertEquals(done, undo())
        assertEquals(setOf("1.jpg", "2.jpg"), folder.contents().keys)
        assertNull(last())

        start(folder.batch("1.jpg", "2.jpg"), RenameFolder.rule("x{number}"))
        cutOff(folder.batch("x1.jpg", "x2.jpg"), again.second, stopped = 0, more = 0)
        assertEquals(done, undo())
        assertEquals("nothing had been renamed", "x1.jpg", folder.contents().keys.min())
        assertTrue(last()!!.isFinished && last()!!.id != before!!.id)
        assertEquals(done, undo())
        assertEquals(setOf("1.jpg", "2.jpg"), folder.contents().keys)
    }

    /** Starting another batch over one that is half done would leave files at temporary names for good. */
    @Test
    fun aHalfDoneBatchComesFirst() {
        folder.add("a.jpg")
        folder.add("b.jpg")
        files.allowed = 1
        start(folder.batch("a.jpg", "b.jpg"))
        files.allowed = Int.MAX_VALUE
        assertEquals(RenameOutcome.Unfinished, start(folder.batch("b.jpg"), RenameFolder.rule("x")))
        assertEquals(setOf("1.jpg", "b.jpg"), folder.contents().keys)
    }

    /** The files stay as they are, and what the app saved about the renamed ones has gone with them. */
    @Test
    fun aHalfDoneBatchCanBeForgotten() {
        folder.add("a.jpg")
        folder.add("b.jpg")
        files.allowed = 1
        start(folder.batch("a.jpg", "b.jpg"))
        files.allowed = Int.MAX_VALUE

        runBlocking { renamer.forget() }

        assertNull(last())
        assertEquals(setOf("1.jpg", "b.jpg"), folder.contents().keys)
        assertEquals(done, start(folder.batch("b.jpg"), RenameFolder.rule("x")))
    }

    @Test
    fun aBatchThatChangesNothingLeavesTheLastOneToUndo() {
        folder.add("a.jpg")
        start(folder.batch("a.jpg"))
        assertEquals(done, start(folder.batch("1.jpg")))
        assertEquals(done, undo())
        assertEquals(setOf("a.jpg"), folder.contents().keys)
    }

    // Undo

    @Test
    fun undoLeavesPhotosEditedSinceAndSaysSo() {
        listOf("a.jpg", "b.jpg", "c.jpg").forEach { folder.add(it) }
        start(folder.batch("a.jpg", "b.jpg", "c.jpg"))
        folder.add("1.jpg", "edited since")
        check(File(folder.path("2.jpg")).delete())

        assertEquals(RenameOutcome.Finished(listOf(folder.path("1.jpg"))), undo())

        assertEquals(mapOf("1.jpg" to "edited since", "c.jpg" to "photo first called c.jpg"), folder.contents())
        assertNull(last())
    }

    /** Without its card every photo looks deleted; the way back must wait, not be forgotten. */
    @Test
    fun undoWaitsForTheCard() {
        folder.add("a.jpg")
        start(folder.batch("a.jpg"))
        files.connected = false
        assertEquals(RenameOutcome.Stopped(folder.path("1.jpg"), RenameFailure.NO_STORAGE), undo())
        files.connected = true
        assertEquals(done, undo())
        assertEquals(setOf("a.jpg"), folder.contents().keys)
    }

    @Test
    fun aCardTakenOutStopsTheBatch() {
        folder.add("a.jpg")
        folder.add("b.jpg")
        files.beforeRename = { files.connected = false }
        val outcome = start(folder.batch("a.jpg", "b.jpg"))
        assertEquals(RenameOutcome.Stopped(folder.path("b.jpg"), RenameFailure.NO_STORAGE), outcome)
        files.connected = true
        files.beforeRename = {}
        assertEquals(done, resume())
        assertEquals(setOf("1.jpg", "2.jpg"), folder.contents().keys)
    }

    @Test
    fun withoutABatchThereIsNothingToDo() {
        assertEquals(done, undo())
        assertEquals(done, resume())
    }

    @Test
    fun letterCaseAloneCanBeChanged() {
        folder.add("IMG_1.JPG")
        val lower = RenameFolder.rule("{name}").copy(letterCase = LetterCase.LOWER, lowercaseExtension = true)
        assertEquals(done, start(folder.batch("IMG_1.JPG"), lower))
        assertEquals(setOf("img_1.jpg"), folder.contents().keys)
    }
}
