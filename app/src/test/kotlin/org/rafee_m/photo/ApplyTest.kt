package org.rafee_m.photo

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FailureReason
import org.rafee_m.photo.core.data.FileOperations
import org.rafee_m.photo.core.data.FileResult
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.Stores
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.feature.organizer.review.ApplyFailure
import org.rafee_m.photo.feature.organizer.review.ApplyState
import org.rafee_m.photo.feature.organizer.review.ReviewScreenState
import org.rafee_m.photo.feature.organizer.review.ReviewViewModel

/** Applying a session: what is done, what is recorded, failures and stopping, on the real store. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ApplyTest {
    /** Records operations; paths in [failing] fail; operations after the first [passing] wait until cancelled. */
    private class FakeFiles : FileOperations {
        val log = mutableListOf<String>()
        val announced = mutableListOf<String>()
        var failing = setOf<String>()
        var passing = Int.MAX_VALUE
        private var calls = 0

        private suspend fun gate() {
            if (++calls > passing) awaitCancellation()
        }

        override suspend fun isChanged(path: String, sizeBytes: Long, modifiedMillis: Long) = false

        override suspend fun delete(path: String): FileResult {
            gate()
            log += "delete $path"
            return if (path in failing) FileResult.Failed(FailureReason.NOT_ALLOWED) else FileResult.Done()
        }

        override suspend fun move(path: String, targetFolder: String): FileResult {
            gate()
            log += "move $path -> $targetFolder"
            return FileResult.Done("$targetFolder/${path.substringAfterLast('/')}")
        }

        override fun announce(paths: Collection<String>) {
            announced += paths
        }
    }

    private lateinit var stores: Stores
    private lateinit var sessions: LiveSessions
    private val files = FakeFiles()
    private var id = 0L

    private fun item(n: Int, decision: Decision, folder: Long? = null) =
        SessionItem(0, "/sd/$n.jpg", "$n.jpg", 10, 0, 0, MediaType.PHOTO, decision, folder)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
        sessions = LiveSessions(stores.sessions, MainScope())
        id = runBlocking {
            val cats = stores.folders.add("/sd/Cats")
            stores.sessions.create(
                SessionSetup("s", listOf("/sd")),
                listOf(
                    item(1, Decision.DELETE),
                    item(2, Decision.KEEP),
                    item(3, Decision.MOVE, cats.id),
                    item(4, Decision.DELETE),
                    item(5, Decision.UNDECIDED),
                ),
            )
        }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun reviewReady(): ReviewViewModel {
        val vm = ReviewViewModel(sessions, stores.folders, stores.sessions, files, id)
        runBlocking {
            withTimeout(TIMEOUT) {
                vm.state.first { it is ReviewScreenState.Ready && it.state.sections.any { s -> s.folder != null } }
            }
        }
        return vm
    }

    private fun ReviewViewModel.awaitFinished(): ApplyState.Finished = runBlocking {
        withTimeout(TIMEOUT) { apply.first { it is ApplyState.Finished } as ApplyState.Finished }
    }

    @Test
    fun appliesDeletesAndMovesAndForgetsOnlyThoseItems() {
        val vm = reviewReady()
        vm.startApply()

        val result = vm.awaitFinished()
        assertEquals(ApplyState.Finished(applied = 3, failures = emptyList(), stopped = false), result)
        assertEquals(listOf("delete /sd/1.jpg", "move /sd/3.jpg -> /sd/Cats", "delete /sd/4.jpg"), files.log)
        assertEquals(listOf("/sd/1.jpg", "/sd/3.jpg", "/sd/Cats/3.jpg", "/sd/4.jpg"), files.announced)
        val left = runBlocking { stores.sessions.load(id) }!!.items
        assertEquals(listOf("2.jpg", "5.jpg"), left.map { it.name })
        assertEquals(2, runBlocking { sessions.acquire(id) }!!.engine.size)
    }

    @Test
    fun aFailedItemKeepsItsDecisionAndIsRetriedByApplyingAgain() {
        files.failing = setOf("/sd/4.jpg")
        val vm = reviewReady()
        vm.startApply()

        val result = vm.awaitFinished()
        assertEquals(2, result.applied)
        assertEquals(listOf(ApplyFailure(result.failures.single().item, FailureReason.NOT_ALLOWED)), result.failures)
        assertEquals("4.jpg", result.failures.single().item.name)
        val left = runBlocking { stores.sessions.load(id) }!!.items
        assertEquals(Decision.DELETE, left.single { it.name == "4.jpg" }.decision)

        files.failing = emptySet()
        vm.dismissApplyResult()
        vm.startApply()
        assertEquals(1, vm.awaitFinished().applied)
    }

    @Test
    fun stoppingKeepsWhatWasDoneAndLeavesTheRestUnchanged() {
        val vm = reviewReady()
        files.passing = 1 // the second operation hangs, as a slow copy would
        vm.startApply()
        runBlocking { withTimeout(TIMEOUT) { vm.apply.first { it is ApplyState.Running && it.done == 1 } } }

        vm.cancelApply()

        val result = vm.awaitFinished()
        assertEquals(ApplyState.Finished(applied = 1, failures = emptyList(), stopped = true), result)
        val left = runBlocking { stores.sessions.load(id) }!!.items.map { it.name }
        assertEquals(listOf("2.jpg", "3.jpg", "4.jpg", "5.jpg"), left)
        assertEquals("only finished work is announced", listOf("/sd/1.jpg"), files.announced)
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
