package org.rafee_m.photo

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionEngine
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.SortField
import org.rafee_m.photo.core.session.SortOrder

/** The Room-backed session store on Android's own SQLite, in memory. */
@RunWith(AndroidJUnit4::class)
class SessionStoreTest {
    private val store = openStores(ApplicationProvider.getApplicationContext(), inMemory = true).sessions

    private fun item(n: Int, type: MediaType = MediaType.PHOTO) =
        SessionItem(0, "/storage/emulated/0/DCIM/My Trip/$n.jpg", "$n.jpg", n * 100L, n.toLong(), n + 1L, type)

    private val setup = SessionSetup(
        name = "Trip",
        sources = listOf("/storage/emulated/0/DCIM/My Trip", "/storage/emulated/0/Pictures/one.jpg"),
        mediaTypes = setOf(MediaType.PHOTO),
        sort = SortOrder(SortField.SIZE, ascending = true),
        seed = 42,
    )

    @Test
    fun createdSessionLoadsBackWithItsSetupAndItemsInOrder() = runBlocking {
        val id = store.create(setup, listOf(item(3), item(1, MediaType.VIDEO), item(2)))

        val loaded = store.load(id)!!

        assertEquals(setup, loaded.info.setup)
        assertEquals(listOf("3.jpg", "1.jpg", "2.jpg"), loaded.items.map { it.name })
        assertEquals(MediaType.VIDEO, loaded.items[1].type)
        assertEquals(3, loaded.items.map { it.id }.distinct().size)
        assertEquals(3 to 3, loaded.info.total to loaded.info.undecided)
    }

    @Test
    fun savedDecisionsOrderAndPositionSurviveAReload() = runBlocking {
        val id = store.create(setup, (1..4).map { item(it) })
        val engine = SessionEngine(store.load(id)!!.items)
        engine.decide(Decision.KEEP)
        engine.decide(Decision.MOVE, targetFolderId = 9)
        engine.undo()
        engine.decide(Decision.DELETE)
        engine.resort(SortOrder(SortField.NAME, ascending = false), seed = 0)
        store.save(id, engine.drainChanges())

        val reloaded = store.load(id)!!
        val again = SessionEngine(reloaded.items, reloaded.info.cursor)

        assertEquals(listOf("1.jpg", "2.jpg", "4.jpg", "3.jpg"), reloaded.items.map { it.name })
        assertEquals(
            listOf(Decision.KEEP, Decision.DELETE, Decision.UNDECIDED, Decision.UNDECIDED),
            reloaded.items.map { it.decision },
        )
        assertNull(reloaded.items[1].targetFolderId)
        assertEquals("4.jpg", again.current?.name)
        assertEquals(2, again.totals.count(Decision.UNDECIDED))
        assertEquals(2, reloaded.info.undecided)
    }

    @Test
    fun sessionListShowsCountsAndPutsTheLatestUsedFirst() = runBlocking {
        val first = store.create(setup.copy(name = "First"), listOf(item(1), item(2)))
        val second = store.create(setup.copy(name = "Second"), listOf(item(3)))
        val engine = SessionEngine(store.load(first)!!.items)
        engine.decide(Decision.KEEP)
        Thread.sleep(2) // updatedAt has millisecond resolution
        store.save(first, engine.drainChanges())

        val sessions = store.sessions.first()

        assertEquals(listOf(first, second), sessions.map { it.id })
        assertEquals(listOf(2 to 1, 1 to 1), sessions.map { it.total to it.undecided })
    }

    @Test
    fun sortAndNameChangesAreStored() = runBlocking {
        val id = store.create(setup, listOf(item(1)))
        store.updateSort(id, SortOrder(SortField.RANDOM), seed = 7)
        store.rename(id, "Renamed")

        val info = store.load(id)!!.info

        assertEquals(SortOrder(SortField.RANDOM), info.setup.sort)
        assertEquals(7L, info.setup.seed)
        assertEquals("Renamed", info.setup.name)
    }

    @Test
    fun deletingASessionRemovesOnlyThatSessionAndItsItems() = runBlocking {
        val gone = store.create(setup, listOf(item(1), item(2)))
        val kept = store.create(setup, listOf(item(3)))

        store.delete(gone)

        assertNull(store.load(gone))
        assertEquals(1, store.load(kept)!!.items.size)
        assertEquals(listOf(kept), store.sessions.first().map { it.id })
    }

    @Test
    fun emptySessionAndEmptySourcesRoundTrip() = runBlocking {
        val id = store.create(setup.copy(sources = emptyList(), mediaTypes = MediaType.entries.toSet()), emptyList())
        val loaded = store.load(id)!!
        assertEquals(emptyList<String>(), loaded.info.setup.sources)
        assertEquals(MediaType.entries.toSet(), loaded.info.setup.mediaTypes)
        assertEquals(0 to 0, loaded.info.total to loaded.info.undecided)
    }
}
