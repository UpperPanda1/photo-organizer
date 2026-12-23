package org.rafee_m.photo

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.DedupScanner
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.DedupDependencies
import org.rafee_m.photo.feature.dedup.results.DeleteState
import org.rafee_m.photo.feature.dedup.results.NotDeleted
import org.rafee_m.photo.feature.dedup.results.NotDeletedReason
import org.rafee_m.photo.feature.dedup.results.Results
import org.rafee_m.photo.feature.dedup.results.ResultsState
import org.rafee_m.photo.feature.dedup.results.ResultsViewModel
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper
import java.time.Duration

/** Deleting from the results: confirm, the 5-second wait with Undo, the check of each file, the outcome. */
@RunWith(AndroidJUnit4::class)
class ResultsDeleteTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val stores = openStores(context, inMemory = true)
    private val files = FakeDedupFiles()
    private val operations = FakeFileOperations(files)
    private val deps = DedupDependencies(stores.dedup, DedupScanner(files, stores.hashes), files, operations)

    private val keeper = "/sd/DCIM/Camera/a.jpg"
    private val exactCopy = "/sd/Download/a.jpg"
    private val similarKeeper = "/sd/DCIM/Camera/b.jpg"
    private val similarCopy = "/sd/WhatsApp/b.jpg"

    private suspend fun open(): ResultsViewModel {
        val photo = FakeDedupFiles.picture(seed = 1)
        files.photo(keeper, photo, content = "same bytes")
        files.photo(exactCopy, photo, content = "same bytes")
        files.photo(similarKeeper, FakeDedupFiles.picture(seed = 2))
        files.photo(similarCopy, FakeDedupFiles.shrunk(FakeDedupFiles.picture(seed = 2), 200))
        val id = stores.dedup.create("Camera", listOf("/sd"), setOf(MediaType.PHOTO))
        return ResultsViewModel(deps, id, MutableStateFlow(DedupConfig())).also { it.ready() }
    }

    private suspend fun ResultsViewModel.ready(): Results = withTimeout(TIMEOUT) {
        var found: Results? = null
        while (found == null) {
            ShadowLooper.idleMainLooper()
            found = (state.value as? ResultsState.Ready)?.results
            if (found == null) delay(10)
        }
        found
    }

    private suspend fun ResultsViewModel.finished(): DeleteState.Finished = withTimeout(TIMEOUT) {
        while (delete.value !is DeleteState.Finished) {
            ShadowLooper.idleMainLooper()
            delay(10)
        }
        delete.value as DeleteState.Finished
    }

    private fun pass(seconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))

    /** The exact copy is marked by default; the similar copy is marked by the user. */
    private suspend fun ResultsViewModel.confirmBoth() {
        setKeep(similarCopy, false)
        askDelete()
        confirmDelete()
    }

    @Test
    fun confirmShowsWhatGoesPerKindThenWaitsFiveSecondsBeforeDeleting() = runBlocking {
        val screen = open()
        screen.setKeep(similarCopy, false)

        screen.askDelete()
        val confirm = screen.delete.value as DeleteState.Confirm
        assertEquals(setOf(exactCopy, similarCopy), confirm.plan.paths)
        assertEquals(mapOf(SetKind.EXACT to 1, SetKind.SIMILAR to 1), confirm.plan.perKind)

        screen.confirmDelete()
        assertEquals(DeleteState.Waiting(count = 2, secondsLeft = 5), screen.delete.value)
        pass(4)
        assertEquals(DeleteState.Waiting(count = 2, secondsLeft = 1), screen.delete.value)
        assertEquals("nothing is deleted while Undo is offered", emptyList<String>(), operations.deleted)
        pass(1)

        val result = screen.finished()
        assertEquals(2, result.deleted)
        assertEquals(setOf(exactCopy, similarCopy), operations.deleted.toSet())
        assertEquals(setOf(exactCopy, similarCopy), operations.announced.toSet())
        assertEquals("both sets are gone", emptyList<Any>(), screen.ready().sets)
        assertEquals("their rows are forgotten", 2, stores.hashes.count.first())
    }

    @Test
    fun theOutcomeIsShownOnlyOnceTheDeletedPhotosHaveLeftTheResults() = runBlocking {
        val screen = open()
        screen.confirmBoth()
        // Unconfined: looks at the results in the very moment the outcome appears.
        val setsAtOutcome = async(Dispatchers.Unconfined) {
            screen.delete.first { it is DeleteState.Finished }
            (screen.state.value as ResultsState.Ready).results.sets
        }
        pass(5)
        screen.finished()

        assertEquals(emptyList<Any>(), setsAtOutcome.await())
    }

    @Test
    fun undoDuringTheWaitDeletesNothing() = runBlocking {
        val screen = open()
        screen.confirmBoth()
        pass(3)

        screen.undoDelete()
        pass(10)

        assertEquals(DeleteState.Idle, screen.delete.value)
        assertEquals(emptyList<String>(), operations.deleted)
        assertEquals(2, screen.ready().sets.size)
    }

    @Test
    fun aPhotoKeptDuringTheWaitIsNotDeleted() = runBlocking {
        val screen = open()
        screen.confirmBoth()

        screen.setKeep(similarCopy, true)
        pass(5)

        assertEquals(1, screen.finished().deleted)
        assertEquals(listOf(exactCopy), operations.deleted)
    }

    @Test
    fun aFileChangedSinceTheScanIsSkipped() = runBlocking {
        val screen = open()
        screen.confirmBoth()

        files.change(similarCopy)
        pass(5)

        val result = screen.finished()
        assertEquals(listOf(exactCopy), operations.deleted)
        assertEquals(listOf(NotDeleted(similarCopy, NotDeletedReason.CHANGED)), result.notDeleted)
    }

    @Test
    fun aCopyWhoseKeptPhotoIsGoneIsNeverDeleted() = runBlocking {
        val screen = open()
        screen.confirmBoth()

        files.deleted += keeper // deleted by another app meanwhile: the copy is now the only one
        pass(5)

        val result = screen.finished()
        assertEquals(listOf(similarCopy), operations.deleted)
        assertEquals(listOf(NotDeleted(exactCopy, NotDeletedReason.KEEPER_CHANGED)), result.notDeleted)
        assertTrue("the copy still exists", exactCopy !in files.deleted)
    }

    /** An ejected card: its photos cannot be seen, but they are not deleted. The file operations tell them apart. */
    @Test
    fun aPhotoOutOfReachIsNotCountedAsDeleted() = runBlocking {
        val screen = open()
        screen.confirmBoth()

        files.deleted += similarCopy // not there any more, as the scan's file access sees it
        operations.refused += similarCopy // but its storage is not connected
        pass(5)

        val result = screen.finished()
        assertEquals(1, result.deleted)
        assertEquals(listOf(NotDeleted(similarCopy, NotDeletedReason.REFUSED)), result.notDeleted)
    }

    @Test
    fun aRefusedDeleteCanBeRetriedWithoutWaitingAgain() = runBlocking {
        val screen = open()
        operations.refused += exactCopy
        screen.confirmBoth()
        pass(5)

        val first = screen.finished()
        assertEquals(listOf(NotDeleted(exactCopy, NotDeletedReason.REFUSED)), first.notDeleted)
        assertTrue(first.canRetry)
        assertEquals("the refused copy's set stays", 1, screen.ready().sets.size)

        operations.refused.clear()
        screen.retryDelete()
        val second = screen.finished()

        assertEquals("the retry adds its delete to the first run's", 2, second.deleted)
        assertEquals(listOf(similarCopy, exactCopy), operations.deleted)
        screen.closeDeleteResult()
        assertEquals(DeleteState.Idle, screen.delete.value)
    }

    @Test
    fun stopDuringADeleteStillRecordsThatDeleteAndStopsBeforeTheNext() = runBlocking {
        val screen = open()
        val gate = CompletableDeferred<Unit>()
        operations.gate = gate
        screen.confirmBoth()
        pass(5)
        withTimeout(TIMEOUT) { while (operations.started == 0) delay(10) }

        screen.stopDelete()
        gate.complete(Unit)
        val result = screen.finished()

        assertEquals(1, operations.deleted.size)
        assertEquals("the delete that had started is counted", 1, result.deleted)
        assertTrue(result.stopped)
        assertEquals("and its set left the results", 1, screen.ready().sets.size)
    }

    @Test
    fun aRetryAddsToTheEarlierOutcome() = runBlocking {
        val screen = open()
        operations.refused += exactCopy
        screen.confirmBoth()
        files.change(similarCopy)
        pass(5)
        assertEquals(0, screen.finished().deleted)

        operations.refused.clear()
        screen.retryDelete()
        val after = screen.finished()

        assertEquals(1, after.deleted)
        assertEquals(listOf(NotDeleted(similarCopy, NotDeletedReason.CHANGED)), after.notDeleted)
    }

    private companion object {
        const val TIMEOUT = 20_000L
    }
}
