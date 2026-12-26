package org.rafee_m.photo

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.OrderBy
import org.rafee_m.photo.core.batch.RenameBatch
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.RenameOrder
import org.rafee_m.photo.core.data.BatchRenamer
import org.rafee_m.photo.core.data.DedupScanner
import org.rafee_m.photo.core.data.DedupScope
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.RenameFiles
import org.rafee_m.photo.core.data.RenameOutcome
import org.rafee_m.photo.core.data.Stores
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.data.testFileOperations
import org.rafee_m.photo.core.dedup.AnalysisOptions
import org.rafee_m.photo.core.dedup.FileState
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.feature.organizer.review.ApplyState
import org.rafee_m.photo.feature.organizer.review.ReviewScreenState
import org.rafee_m.photo.feature.organizer.review.ReviewViewModel
import java.io.File
import kotlin.system.measureTimeMillis

/** What the app saved about a photo goes with it when a batch renames it, and comes back with an undo. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class RenameFollowTest {
    @get:Rule
    val temp = TemporaryFolder()

    private lateinit var stores: Stores
    private lateinit var folder: RenameFolder
    private lateinit var renamer: BatchRenamer
    private val number = RenameFolder.rule("{number}")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
        folder = RenameFolder(temp.newFolder("DCIM"))
        renamer = BatchRenamer(stores.renames, WatchedRenameFiles())
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun start(batch: RenameBatch) = renamer.start(batch, batch.plan(number))

    private fun File.item(decision: Decision) =
        SessionItem(0, path, name, length(), 0, lastModified() / 1_000 * 1_000, MediaType.PHOTO, decision)

    private suspend fun apply(session: Long) {
        val sessions = LiveSessions(stores.sessions, MainScope())
        val vm =
            ReviewViewModel(sessions, stores.folders, stores.sessions, testFileOperations(allowRename = true), session)
        withTimeout(5_000) {
            vm.state.first { it is ReviewScreenState.Ready }
            vm.startApply()
            vm.apply.first { it is ApplyState.Finished }
        }
    }

    private suspend fun decisions(session: Long) =
        stores.sessions.load(session)!!.items.associate { (it.path to it.name) to it.decision }

    /** The plan's hazard (§4.1): two photos swap names while a session has one of them marked for deletion. */
    @Test
    fun aDecisionFollowsItsPhoto() = runBlocking {
        val two = folder.add("2.jpg", "marked for deletion")
        val one = folder.add("1.jpg", "to keep")
        val session = stores.sessions.create(
            SessionSetup("s", listOf(one.path, folder.dir.path)),
            listOf(two.item(Decision.DELETE), one.item(Decision.KEEP)),
        )
        val before = decisions(session)

        start(folder.batch("2.jpg", "1.jpg"))

        val after = mapOf(
            (one.path to "1.jpg") to Decision.DELETE,
            (two.path to "2.jpg") to Decision.KEEP,
        )
        assertEquals(after, decisions(session))
        assertEquals(listOf(two.path, folder.dir.path), stores.sessions.load(session)!!.info.setup.sources)

        renamer.undo()
        assertEquals(before, decisions(session))
        assertEquals(listOf(one.path, folder.dir.path), stores.sessions.load(session)!!.info.setup.sources)

        start(folder.batch("2.jpg", "1.jpg"))
        apply(session)
        assertEquals(mapOf("2.jpg" to "to keep"), folder.contents())
    }

    /** A batch that is left half done: a rename the journal does not know of yet still takes the decision along. */
    @Test
    fun aDecisionFollowsItsPhotoWhenTheRestIsLeftAsItIs() = runBlocking {
        val photo = folder.add("a.jpg")
        folder.add("b.jpg")
        val session = stores.sessions.create(SessionSetup("s", listOf("/sd")), listOf(photo.item(Decision.DELETE)))
        val files = WatchedRenameFiles().apply { allowed = 0 }
        renamer = BatchRenamer(stores.renames, files)
        start(folder.batch("a.jpg", "b.jpg"))
        check(photo.renameTo(File(folder.path("1.jpg")))) // carried out, then the app was killed

        renamer.forget()

        assertEquals(mapOf((folder.path("1.jpg") to "1.jpg") to Decision.DELETE), decisions(session))
    }

    /** Find Duplicates finds its choices by path alone: one left behind would mark the photo that comes there. */
    @Test
    fun aMarkFollowsItsPhotoAndNoOldOneWaitsAtTheNewName() = runBlocking {
        folder.add("2.jpg")
        folder.add("1.jpg")
        folder.add("a.jpg")
        val store = stores.dedup
        val session = store.create("d", listOf(folder.path("2.jpg"), "/sd"), setOf(MediaType.PHOTO))
        store.setMarks(
            session,
            // 3.jpg was deleted by another app long ago; "a" will get that name.
            mapOf(folder.path("2.jpg") to false, folder.path("1.jpg") to true, folder.path("3.jpg") to false),
        )

        start(folder.batch("2.jpg", "1.jpg", "a.jpg"))

        assertEquals(mapOf(folder.path("1.jpg") to false, folder.path("2.jpg") to true), store.marks(session))
        assertEquals(listOf(folder.path("1.jpg"), "/sd"), store.session(session)!!.sources)
    }

    /** Fingerprints and "same scene" verdicts cost a decode per photo: they stay valid under the new names. */
    @Test
    fun aScanAfterARenameReadsNothingAgain() = runBlocking {
        val photos = FakeDedupFiles()
        val scene = FakeDedupFiles.picture(seed = 5)
        listOf("b.jpg", "a.jpg", "c.jpg").forEachIndexed { i, name ->
            folder.add(name)
            val picture = if (i < 2) scene else FakeDedupFiles.picture(seed = 9)
            photos.photo(folder.path(name), picture, taken = 1_000L * i)
        }
        val scanner = DedupScanner(photos, stores.hashes)
        val scope = DedupScope(listOf(folder.dir.path), setOf(MediaType.PHOTO))
        // As Android counts it: a rename is a change too.
        photos.files.replaceAll { it.copy(generation = 1) }
        val first = scanner.scan(scope, AnalysisOptions())
        photos.decodes = 0

        start(folder.batch("b.jpg", "a.jpg", "c.jpg"))
        val names = mapOf("b.jpg" to "1.jpg", "a.jpg" to "2.jpg", "c.jpg" to "3.jpg")
        photos.files.replaceAll { it.renamed(folder.path(names.getValue(File(it.path).name))) }
        val again = scanner.scan(scope, AnalysisOptions())

        assertEquals("photos read again", 0, photos.decodes)
        assertEquals(first.analysis.files.size, again.analysis.files.size)
    }

    private fun MediaFile.renamed(path: String) = copy(path = path, generation = generation!! + 1)

    /** Everything around the renames, for a large batch: it must not outweigh them. */
    @Test
    fun aLargeBatchIsJournaledQuickly() = runBlocking {
        val count = 5_000
        val paths = (1..count).map { "/sd/DCIM/IMG_$it.jpg" }
        val items = paths.map {
            SessionItem(0, it, it.substringAfterLast('/'), 1, 0, 0, MediaType.PHOTO, Decision.KEEP)
        }
        val session = stores.sessions.create(SessionSetup("s", listOf("/sd")), items)
        stores.dedup.create("d", listOf("/sd"), setOf(MediaType.PHOTO)).let { id ->
            stores.dedup.setMarks(id, paths.associateWith { true })
        }
        val renamer = BatchRenamer(stores.renames, PretendFiles(paths))
        val batch = RenameBatch(paths.map { RenameFile(it, 1, 0) }, emptyMap()) { error("no date asked for") }

        val took = measureTimeMillis { assertEquals(RenameOutcome.Finished(emptyList()), start(renamer, batch)) }

        println("rename of $count photos without the renames themselves: $took ms")
        assertTrue("$took ms", took < 20_000)
        assertEquals("/sd/DCIM/0001.jpg", stores.sessions.load(session)!!.items.first().path)
    }

    private suspend fun start(renamer: BatchRenamer, batch: RenameBatch) =
        renamer.start(batch, batch.plan(number.copy(order = RenameOrder(OrderBy.NAME))))

    /** Files that exist only as names. */
    private class PretendFiles(paths: List<String>) : RenameFiles {
        private val there = paths.toHashSet()

        override fun state(path: String) = if (path in there) FileState(1, 0) else null

        override fun isTaken(path: String) = path in there

        override fun isConnected(path: String) = true

        override fun rename(from: String, to: String) = there.remove(from) && there.add(to)

        override fun announce(paths: Collection<String>) = Unit
    }
}
