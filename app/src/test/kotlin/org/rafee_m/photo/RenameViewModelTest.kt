package org.rafee_m.photo

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.OrderBy
import org.rafee_m.photo.core.batch.RenameOrder
import org.rafee_m.photo.core.data.RenameFailure
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.batch.RenameRun
import org.rafee_m.photo.feature.batch.StopCause
import org.rafee_m.photo.feature.batch.rename.RenameForm
import org.rafee_m.photo.feature.batch.rename.RenameSettingsStore
import org.rafee_m.photo.feature.batch.rename.RenameState
import org.rafee_m.photo.feature.batch.rename.RenameViewModel
import java.io.File
import java.io.IOException

/** From the picked files to new names on the storage, and back, with everything that can come between. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class RenameViewModelTest {
    private val batch = BatchFixture()
    private lateinit var viewModel: RenameViewModel

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() {
        // Waited for: what it still sends to the main dispatcher would meet the reset below.
        runBlocking { viewModel.viewModelScope.coroutineContext.job.cancelAndJoin() }
        batch.close()
        Dispatchers.resetMain()
    }

    private fun open(form: RenameForm? = null) {
        if (form != null) runBlocking { batch.settings.used(form) }
        viewModel = RenameViewModel(batch.deps, listOf(batch.folder.dir.path), MediaType.entries.toSet())
    }

    private fun state(until: (RenameState) -> Boolean = { it.isUpToDate }): RenameState =
        runBlocking { withTimeout(TIMEOUT) { viewModel.state.first(until) } }

    private fun run(until: (RenameRun) -> Boolean): RenameRun =
        runBlocking { withTimeout(TIMEOUT) { viewModel.run.first(until) } }

    private fun result() = run { it !is RenameRun.Running && it != RenameRun.Idle }

    private fun type(pattern: String) = viewModel.change { it.copy(pattern = pattern) }

    private fun newNames() = state().preview!!.items.map { it.newName }

    private val byName = RenameForm("Trip_{number}", order = RenameOrder(OrderBy.NAME))

    @Test
    fun theNewNamesFollowEveryChange() {
        batch.photos("b.jpg", "a.jpg")
        open(byName)
        assertEquals(listOf("Trip_1.jpg", "Trip_2.jpg"), newNames())
        assertEquals(listOf("a.jpg", "b.jpg"), state().preview!!.items.map { it.file.name })

        viewModel.change { it.copy(order = RenameOrder(OrderBy.NAME, ascending = false)) }
        assertEquals(listOf("b.jpg", "a.jpg"), state().preview!!.items.map { it.file.name })
        type("x{")
        assertFalse(state { it.problem != null }.canRename)
        type("Cat_{number}")
        assertEquals("Cat_1.jpg", newNames().first())
    }

    /** Opening thousands of photos takes a while: none for a rule that needs none, and none twice. */
    @Test
    fun photosAreOpenedOnceAndOnlyWhenNeeded() {
        batch.photos("a.jpg", "b.jpg", "clip.mp4")
        open(byName)
        state()
        assertEquals(emptyList<String>(), batch.library.opened)

        type("{date}")
        assertEquals(listOf("20250220.jpg", "20250221.jpg", "20250222.mp4"), newNames())
        type("{time}")
        assertEquals("the camera's clock, not the phone's", "091503.jpg", newNames().first())
        type("{camera}{name}")
        state()
        assertEquals(listOf("a.jpg", "b.jpg"), batch.library.opened)
    }

    /** What was read before the interruption counts: also for a rule that needs nothing more. */
    @Test
    fun aChangeWhilePhotosAreReadIsNotHeldUp() {
        batch.photos("a.jpg")
        open(byName)
        state()
        batch.library.mayOpen = CompletableDeferred()
        type("{date}")
        assertEquals(1, state { it.reading != null }.reading?.total)
        assertFalse(viewModel.state.value.canRename)

        type("Cat_{number}")
        assertEquals(listOf("Cat_1.jpg"), newNames())
        assertNull(viewModel.state.value.reading)

        batch.library.mayOpen.complete(Unit)
        type("{date}")
        assertEquals(listOf("20250220.jpg"), newNames())
    }

    @Test
    fun aRenameDoesWhatThePreviewShowsAndIsRemembered() {
        batch.photos("a.jpg", "b.jpg")
        open()
        state()
        type("Trip_{number:01}")
        state()

        viewModel.rename()

        assertEquals(RenameRun.Renamed(2), result())
        assertEquals(setOf("Trip_01.jpg", "Trip_02.jpg"), batch.names())
        runBlocking {
            withTimeout(TIMEOUT) { batch.settings.recent.first { it == listOf("Trip_{number:01}") } }
            assertEquals("Trip_{number:01}", batch.settings.last().pattern)
        }
    }

    /** On a full phone the choices cannot be stored. That is no reason to end the app in the middle of a rename. */
    @Test
    fun choicesThatCannotBeRememberedDoNoHarm() {
        open()
        val full = object : DataStore<Preferences> {
            override val data = flowOf(emptyPreferences())

            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                throw IOException("no space left on device")
        }
        runBlocking { RenameSettingsStore(full).used(byName) }
    }

    /** Android's index can be behind; asking it again gave the same old list, and the rename never started. */
    @Test
    fun filesThatChangedAreReadFromTheStorageAndTheNextTryWorks() {
        batch.photos("a.jpg", "b.jpg", "c.jpg")
        open(byName.copy(pattern = "Trip_{number} {camera}"))
        state()
        File(batch.folder.path("a.jpg")).delete()
        batch.folder.add("b.jpg", "edited meanwhile", RenameFolder.MODIFIED + 60_000)
        val before = batch.folder.contents()

        viewModel.rename()

        val again = state { it.filesChanged && it.isUpToDate }
        assertEquals("nothing was renamed", before, batch.folder.contents())
        assertEquals(listOf("b.jpg", "c.jpg"), again.preview!!.items.map { it.file.name })
        assertEquals("only the edited one again", "b.jpg", batch.library.opened.drop(3).single())
        assertEquals(RenameRun.Idle, run { it == RenameRun.Idle })

        viewModel.rename()
        assertEquals(RenameRun.Renamed(2), result())
        assertEquals("edited meanwhile", batch.folder.contents()["Trip_1.jpg"])
        assertFalse(viewModel.state.value.filesChanged)
    }

    /** Everything that makes a new preview: the choice must not get lost on the way, nor be undone by it. */
    @Test
    fun aPhotoLeftOutStaysOutUntilItIsTakenInAgain() {
        batch.photos("a.jpg", "b.jpg", "c.jpg")
        open(byName)
        state()
        val b = batch.folder.path("b.jpg")
        viewModel.toggle(b)
        assertEquals(listOf("Trip_1.jpg", "b.jpg", "Trip_2.jpg"), newNames())
        assertEquals(2, viewModel.state.value.chosen)

        type("Cat_{number}")
        assertEquals(listOf("Cat_1.jpg", "b.jpg", "Cat_2.jpg"), newNames())
        viewModel.change { it.copy(order = RenameOrder(OrderBy.NAME, ascending = false)) }
        assertEquals(listOf("Cat_1.jpg", "b.jpg", "Cat_2.jpg"), newNames())

        batch.folder.add("a.jpg", "edited meanwhile", RenameFolder.MODIFIED + 60_000)
        viewModel.rename()
        assertEquals(setOf(b), state { it.filesChanged && it.isUpToDate }.leftOut)
        run { it == RenameRun.Idle }

        viewModel.rename()
        assertEquals(RenameRun.Renamed(2), result())
        assertEquals(setOf("Cat_1.jpg", "b.jpg", "Cat_2.jpg"), batch.names())
        viewModel.undo()
        run { it is RenameRun.Undone }
        assertEquals(listOf("Cat_1.jpg", "b.jpg", "Cat_2.jpg"), newNames())

        viewModel.toggle(b)
        assertEquals(listOf("Cat_1.jpg", "Cat_2.jpg", "Cat_3.jpg"), newNames())
    }

    /** Either half stands for both, on the way out and on the way in. */
    @Test
    fun aPhotoAndItsRawFileGoOutAndComeInTogether() {
        batch.photos("a.jpg", "a.dng", "b.jpg")
        batch.library.index = batch.library.index.map { it.copy(takenMillis = 0) }
        open(byName)
        state()
        val pair = setOf("a.jpg", "a.dng").map(batch.folder::path).toSet()
        viewModel.toggle(batch.folder.path("a.jpg"))
        assertEquals(pair, state().leftOut)
        assertEquals(1, state().chosen)
        viewModel.toggle(batch.folder.path("a.dng"))
        assertEquals(emptySet<String>(), state().leftOut)
        assertEquals(setOf("Trip_1.jpg", "Trip_1.dng", "Trip_2.jpg"), newNames().toSet())
    }

    /** What is shown as left out, and what the button does, never differ: also not for a moment. */
    @Test
    fun theButtonWaitsForThePreviewWithoutThePhoto() {
        batch.photos("a.jpg")
        open(byName)
        state()
        viewModel.toggle(batch.folder.path("a.jpg"))
        viewModel.rename()
        assertFalse(state().canRename)
        assertEquals(0, viewModel.state.value.chosen)
        assertEquals(setOf("a.jpg"), batch.names())
    }

    /** A file that is gone is no longer left out, or the count of the others would be one too few. */
    @Test
    fun aFileThatIsGoneIsNotCountedAsLeftOut() {
        batch.photos("a.jpg", "b.jpg", "c.jpg")
        open(byName)
        state()
        viewModel.toggle(batch.folder.path("a.jpg"))
        state()
        File(batch.folder.path("a.jpg")).delete()
        File(batch.folder.path("b.jpg")).delete()
        viewModel.rename()
        val again = state { it.filesChanged && it.isUpToDate }
        assertEquals(1, again.chosen)
        assertEquals(emptySet<String>(), again.leftOut)
    }

    @Test
    fun afterAnUndoTheSameFilesCanBeRenamedAnotherWay() {
        batch.photos("a.jpg", "b.jpg")
        open(byName)
        state()
        viewModel.rename()
        result()

        viewModel.undo()

        assertEquals(RenameRun.Undone(emptyList()), run { it is RenameRun.Undone })
        assertEquals(setOf("a.jpg", "b.jpg"), batch.names())
        viewModel.closeResult()
        type("Cat_{number}")
        state()
        viewModel.rename()
        assertEquals(RenameRun.Renamed(2), result())
        assertEquals(setOf("Cat_1.jpg", "Cat_2.jpg"), batch.names())
    }

    /** Nothing was written down, so there is nothing to continue: it must not look half done. */
    @Test
    fun anErrorBeforeTheFirstFileMeansNothingWasRenamed() {
        batch.photos("a.jpg")
        open(byName)
        state()
        batch.files.beforeLook = { throw IOException("no storage") }
        viewModel.rename()
        assertEquals(RenameRun.NotStarted(StopCause.NotSaved), result())
        assertEquals(setOf("a.jpg"), batch.names())
    }

    /** Refused at the very first file (a read-only card): it said that some files had their new names. */
    @Test
    fun aRenameRefusedAtItsFirstFileIsNotHalfDone() {
        batch.photos("a.jpg", "b.jpg")
        open(byName)
        state()
        batch.files.allowed = 0
        viewModel.rename()
        val cause = StopCause.AtFile(batch.folder.path("a.jpg"), RenameFailure.NOT_ALLOWED)
        assertEquals(RenameRun.NotStarted(cause), result())
        assertNull(runBlocking { batch.renamer.last.first() })

        viewModel.closeResult()
        batch.files.allowed = Int.MAX_VALUE
        viewModel.rename()
        assertEquals(RenameRun.Renamed(2), run { it is RenameRun.Renamed })
    }

    @Test
    fun aRenameStoppedHalfwayCanBeContinued() {
        batch.photos("a.jpg", "b.jpg", "c.jpg")
        open(byName)
        state()
        var renames = 0
        batch.files.beforeRename = { if (++renames == 2) viewModel.stop() }

        viewModel.rename()

        assertEquals(RenameRun.Stopped(undoing = false, StopCause.User), result())
        assertEquals(setOf("Trip_1.jpg", "Trip_2.jpg", "c.jpg"), batch.names())
        viewModel.resume()
        assertEquals(RenameRun.Renamed(3), run { it is RenameRun.Renamed })
        assertEquals(setOf("Trip_1.jpg", "Trip_2.jpg", "Trip_3.jpg"), batch.names())
    }

    /** Stop tapped during the very last file: everything is done, so nothing is half done. */
    @Test
    fun aStopThatComesTooLateIsAFinishedRename() {
        batch.photos("a.jpg", "b.jpg")
        open(byName)
        state()
        var renames = 0
        batch.files.beforeRename = { if (++renames == 2) viewModel.stop() }
        viewModel.rename()
        assertEquals(RenameRun.Renamed(2), result())
    }

    @Test
    fun aFileThatCannotBeRenamedIsNamedAndTheRestUndone() {
        batch.photos("a.jpg", "b.jpg", "c.jpg")
        open(byName)
        state()
        batch.files.allowed = 1
        viewModel.rename()
        val cause = StopCause.AtFile(batch.folder.path("b.jpg"), RenameFailure.NOT_ALLOWED)
        assertEquals(RenameRun.Stopped(undoing = false, cause), result())

        batch.files.allowed = Int.MAX_VALUE
        viewModel.undo()
        assertEquals(RenameRun.Undone(emptyList()), run { it is RenameRun.Undone })
        assertEquals(setOf("a.jpg", "b.jpg", "c.jpg"), batch.names())
    }

    /** A write that fails (full storage) is thrown: the app says so and goes on, it does not crash. */
    @Test
    fun anErrorWhileRenamingLeavesABatchThatCanBeContinued() {
        batch.photos("a.jpg", "b.jpg")
        open(byName)
        state()
        var renames = 0
        batch.files.beforeRename = { if (++renames == 2) throw IOException("disk full") }
        viewModel.rename()
        assertEquals(RenameRun.Stopped(undoing = false, StopCause.NotSaved), result())
        viewModel.resume()
        assertEquals(RenameRun.Renamed(2), run { it is RenameRun.Renamed })
    }

    /** The journal keeps one rename: starting another would leave the first one's files where they are. */
    @Test
    fun aRenameHalfDoneFromBeforeComesFirst() {
        batch.photos("a.jpg", "b.jpg")
        open(byName)
        state()
        batch.files.allowed = 1
        viewModel.rename()
        result()
        viewModel.closeResult()
        val names = batch.names()

        viewModel.rename()

        assertEquals(RenameRun.Stopped(undoing = false, StopCause.Earlier), result())
        assertEquals(names, batch.names())
    }

    /** Leaving a photo out means going back to the picker: what was typed was gone when it came to the names again. */
    @Test
    fun choicesNotUsedYetAreThereAfterAnotherLookAtThePicker() {
        batch.photos("a.jpg", "b.jpg")
        open()
        state()
        val typed = RenameForm("Oslo {number:01}", order = RenameOrder(OrderBy.NAME, ascending = false))
        viewModel.change { typed }
        runBlocking { viewModel.viewModelScope.coroutineContext.job.cancelAndJoin() }

        batch.photos("a.jpg")
        open()
        assertEquals(typed, state().form)

        viewModel.rename()
        assertEquals(RenameRun.Renamed(1), result())
        runBlocking { withTimeout(TIMEOUT) { batch.settings.recent.first { it == listOf(typed.pattern) } } }
        assertEquals("used now, and stored like any other", typed, runBlocking { batch.settings.last() })
    }

    @Test
    fun nothingPickedToRenameIsSaid() {
        open()
        assertEquals(0, state { !it.isLoading }.files)
        assertFalse(viewModel.state.value.canRename)
        assertNull(viewModel.sample("{name}"))
    }

    @Test
    fun aSampleShowsWhatAWordGivesForTheFirstPhoto() {
        batch.photos("IMG_0041.jpg")
        open()
        state()
        assertEquals("0041", viewModel.sample("{name:-4}"))
        assertEquals("20 February 2025", viewModel.sample("{date:DD MMMM YYYY}"))
        assertNull(viewModel.sample("{name:20-}"))
        assertNull(viewModel.sample("{date:"))
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
