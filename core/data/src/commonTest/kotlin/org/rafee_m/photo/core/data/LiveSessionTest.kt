package org.rafee_m.photo.core.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionChanges
import org.rafee_m.photo.core.session.SessionInfo
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.SortField
import org.rafee_m.photo.core.session.SortOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LiveSessionTest {
    /** In-memory storage that records every write and can be told to fail or to stall. */
    private class FakeRepository(count: Int) : SessionRepository {
        var items = (1L..count).map { SessionItem(it, "/p/$it", "$it", 1, it, it, MediaType.PHOTO) }
        var cursor = 0
        val saves = mutableListOf<SessionChanges>()
        val sorts = mutableListOf<SortOrder>()
        var failNext = false
        var stall: CompletableDeferred<Unit>? = null

        override suspend fun load(id: Long) = if (id != ID) {
            null
        } else {
            StoredSession(SessionInfo(ID, SessionSetup("s", emptyList()), cursor, 0, 0, items.size, 0), items)
        }

        override suspend fun save(sessionId: Long, changes: SessionChanges) {
            stall?.await()
            if (failNext) {
                failNext = false
                error("disk full")
            }
            saves += changes
            val byId = changes.items.associateBy { it.id }
            items = items.map { byId[it.id] ?: it }
            cursor = changes.cursor
        }

        override suspend fun updateSort(sessionId: Long, sort: SortOrder, seed: Long) {
            if (failNext) {
                failNext = false
                error("disk full")
            }
            sorts += sort
        }
    }

    private fun TestScope.sessions(repo: FakeRepository) = LiveSessions(repo, backgroundScope, SAVE_DELAY)

    @Test
    fun quickSuccessiveChangesAreSavedTogetherAfterAPause() = runTest {
        val repo = FakeRepository(5)
        val live = sessions(repo).acquire(ID)!!

        repeat(3) { live.edit { decide(Decision.KEEP) } }
        advanceTimeBy(SAVE_DELAY - 1)
        runCurrent()
        assertTrue(repo.saves.isEmpty(), "nothing is written while the user keeps swiping")

        advanceTimeBy(2)
        runCurrent()
        assertEquals(1, repo.saves.size)
        assertEquals(3, repo.saves.single().items.size)
        assertEquals(3L, live.revision.value)
    }

    @Test
    fun undoneChangeStillSavesOnlyTheLatestState() = runTest {
        val repo = FakeRepository(2)
        val live = sessions(repo).acquire(ID)!!
        live.edit { decide(Decision.DELETE) }
        live.edit { undo() }
        live.flush()
        assertEquals(listOf(Decision.UNDECIDED), repo.saves.single().items.map { it.decision })
        live.flush()
        assertEquals(1, repo.saves.size, "flushing with nothing new writes nothing")
    }

    @Test
    fun aFailedSaveKeepsTheDecisionsForTheNextAttempt() = runTest {
        val repo = FakeRepository(2)
        val live = sessions(repo).acquire(ID)!!
        live.edit { decide(Decision.DELETE) }
        repo.failNext = true

        live.flush()
        assertTrue(repo.saves.isEmpty())
        live.flush()

        assertEquals(Decision.DELETE, repo.items[0].decision)
        assertEquals(1, repo.cursor)
    }

    @Test
    fun screensShareOneSessionAndTheLastOneToLeaveSavesIt() = runTest {
        val repo = FakeRepository(2)
        val sessions = sessions(repo)
        val swipe = sessions.acquire(ID)!!
        val review = sessions.acquire(ID)!!
        assertSame(swipe, review)

        swipe.edit { decide(Decision.KEEP) }
        sessions.release(review)
        runCurrent()
        assertTrue(repo.saves.isEmpty(), "still in use by the swipe screen")
        sessions.release(swipe)
        runCurrent()
        assertEquals(1, repo.saves.size)
        assertNull(sessions.acquire(MISSING))
    }

    @Test
    fun reopeningWaitsForTheClosingSaveInsteadOfReadingStaleData() = runTest {
        val repo = FakeRepository(2)
        val sessions = sessions(repo)
        val first = sessions.acquire(ID)!!
        first.edit { decide(Decision.DELETE) }
        repo.stall = CompletableDeferred()
        sessions.release(first)
        runCurrent()

        var reopened: LiveSession? = null
        backgroundScope.launch { reopened = sessions.acquire(ID) }
        runCurrent()
        assertNull(reopened, "must not load while the closing save is still running")

        repo.stall!!.complete(Unit)
        runCurrent()
        assertNotSame(first, reopened)
        assertEquals(Decision.DELETE, reopened!!.engine.itemAt(0).decision)
    }

    @Test
    fun sortChangeReordersAndStoresTheChoice() = runTest {
        val repo = FakeRepository(3)
        val live = sessions(repo).acquire(ID)!!
        val newest = SortOrder(SortField.DATE_TAKEN, ascending = false)

        live.changeSort(newest, seed = 1)
        advanceTimeBy(SAVE_DELAY + 1) // background work only runs as virtual time advances
        runCurrent()

        assertEquals(listOf(newest), repo.sorts)
        assertEquals(newest, live.info.setup.sort)
        assertEquals(listOf(3L, 2L, 1L), repo.saves.last().order)
    }

    /** The order is as chosen as long as the session is open; the app goes on. */
    @Test
    fun anOrderThatCannotBeStoredDoesNoHarm() = runTest {
        val repo = FakeRepository(3)
        val live = sessions(repo).acquire(ID)!!
        val newest = SortOrder(SortField.DATE_TAKEN, ascending = false)
        var failure: Exception? = null
        live.onSaveFailed = { failure = it }
        repo.failNext = true

        live.changeSort(newest, seed = 1)
        runCurrent()

        assertEquals("disk full", failure?.message)
        assertEquals(newest, live.info.setup.sort)
    }

    private companion object {
        const val ID = 1L
        const val MISSING = 2L
        const val SAVE_DELAY = 1000L
    }
}
