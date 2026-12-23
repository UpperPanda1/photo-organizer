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
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FailureReason
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.Stores
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.data.testFileOperations
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.feature.organizer.review.ApplyState
import org.rafee_m.photo.feature.organizer.review.ReviewScreenState
import org.rafee_m.photo.feature.organizer.review.ReviewViewModel
import java.io.File

/**
 * Applying a session, on real files and the real store, after another app changed or renamed files: a decision is
 * about the photo the user saw, not about whatever is at its path now.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ApplyChangedFileTest {
    @get:Rule
    val temp = TemporaryFolder()

    private lateinit var stores: Stores

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun photo(name: String, content: String, modified: Long = MODIFIED) = File(temp.root, name).apply {
        writeText(content)
        check(setLastModified(modified))
    }

    /** As the scan lists it: MediaStore knows the date to the second only. */
    private fun File.decided(decision: Decision, folder: Long? = null) = SessionItem(
        id = 0,
        path = path,
        name = name,
        sizeBytes = length(),
        dateTaken = 0,
        dateModified = lastModified() / 1_000 * 1_000,
        type = MediaType.PHOTO,
        decision = decision,
        targetFolderId = folder,
    )

    private val cats get() = File(temp.root, "Cats")

    private fun addCats(): Long = runBlocking { stores.folders.add(cats.path).id }

    private fun session(vararg items: SessionItem): Long =
        runBlocking { stores.sessions.create(SessionSetup("s", listOf(temp.root.path)), items.toList()) }

    private fun left(session: Long) = runBlocking { stores.sessions.load(session) }!!.items

    private fun apply(session: Long): ApplyState.Finished = runBlocking {
        val sessions = LiveSessions(stores.sessions, MainScope())
        val files = testFileOperations(allowRename = true)
        val vm = ReviewViewModel(sessions, stores.folders, stores.sessions, files, session)
        withTimeout(TIMEOUT) {
            vm.state.first { it is ReviewScreenState.Ready }
            vm.startApply()
            vm.apply.first { it is ApplyState.Finished } as ApplyState.Finished
        }
    }

    /** IMG_1 is marked for deletion; a renaming app then calls it Trip_1 and gives IMG_2 its old name. */
    @Test
    fun anotherPhotoThatTookThePathIsNotDeleted() {
        val marked = photo("IMG_1.jpg", "the marked photo")
        val session = session(marked.decided(Decision.DELETE))
        check(marked.renameTo(File(temp.root, "Trip_1.jpg")))
        check(photo("IMG_2.jpg", "a photo nobody marked").renameTo(marked))

        val result = apply(session)

        assertEquals("a photo nobody marked", marked.takeIf { it.exists() }?.readText())
        assertEquals(0, result.applied)
        assertEquals(listOf("IMG_1.jpg" to FailureReason.CHANGED), result.failures.map { it.item.name to it.reason })
        assertEquals("the decision stays", listOf(Decision.DELETE), left(session).map { it.decision })
    }

    @Test
    fun anotherPhotoThatTookThePathIsNotMoved() {
        val marked = photo("IMG_1.jpg", "the marked photo")
        val session = session(marked.decided(Decision.MOVE, addCats()))
        check(marked.delete())
        photo("IMG_1.jpg", "a photo nobody marked")

        val result = apply(session)

        assertEquals("a photo nobody marked", marked.takeIf { it.exists() }?.readText())
        assertFalse(cats.exists())
        assertEquals(0, result.applied)
        assertEquals(listOf(Decision.MOVE), left(session).map { it.decision })
    }

    /** Uncompressed photos of one camera all have the same size: the date decides. */
    @Test
    fun anotherPhotoOfTheSameSizeIsNotDeleted() {
        val marked = photo("IMG_1.bmp", "photo 1")
        val session = session(marked.decided(Decision.DELETE))
        photo("IMG_1.bmp", "photo 2", modified = MODIFIED + 2_000)

        assertEquals(1, apply(session).failures.size)
        assertEquals("photo 2", marked.takeIf { it.exists() }?.readText())
    }

    /** One changed photo does not hold up the others; a file already gone still counts as deleted. */
    @Test
    fun unchangedAndGonePhotosAreAppliedAsBefore() {
        val delete = photo("a.jpg", "a")
        val move = photo("b.jpg", "b")
        val gone = photo("c.jpg", "c")
        val changed = photo("d.jpg", "d")
        val session = session(
            changed.decided(Decision.DELETE),
            delete.decided(Decision.DELETE),
            move.decided(Decision.MOVE, addCats()),
            gone.decided(Decision.DELETE),
        )
        check(gone.delete())
        photo("d.jpg", "edited since")

        val result = apply(session)

        assertEquals(3, result.applied)
        assertEquals(listOf("d.jpg"), result.failures.map { it.item.name })
        assertFalse(delete.exists())
        assertEquals("b", File(cats, "b.jpg").readText())
        assertEquals(listOf("d.jpg"), left(session).map { it.name })
    }

    private companion object {
        const val TIMEOUT = 5_000L

        /** With milliseconds, as file systems keep them. */
        const val MODIFIED = 1_700_000_000_789L
    }
}
