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
import org.rafee_m.photo.core.dedup.DismissedPair
import org.rafee_m.photo.core.session.MediaType

/** The deduplicator's sessions, choices and dismissed pairs, on Android's own SQLite in memory. */
@RunWith(AndroidJUnit4::class)
class DedupStoreTest {
    private val stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
    private val store = stores.dedup

    @Test
    fun aSessionKeepsItsSourcesTypesAndLastSummary() = runBlocking {
        val id = store.create("DCIM +1", listOf("/sd/DCIM", "/sd/WhatsApp/a.jpg"), setOf(MediaType.PHOTO))
        assertNull(store.session(id)!!.scannedAt)

        store.saveSummary(id, setCount = 7, freeableBytes = 12_345)

        val info = store.sessions.first().single()
        assertEquals(listOf("/sd/DCIM", "/sd/WhatsApp/a.jpg"), info.sources)
        assertEquals(setOf(MediaType.PHOTO), info.mediaTypes)
        assertEquals(7 to 12_345L, info.setCount to info.freeableBytes)
        assertEquals(true, info.scannedAt != null)
    }

    @Test
    fun choicesAreSetChangedAndClearedPerSession() = runBlocking {
        val one = store.create("A", listOf("/a"), setOf(MediaType.PHOTO))
        val two = store.create("B", listOf("/b"), setOf(MediaType.PHOTO))

        store.setMarks(one, mapOf("/a/1.jpg" to false, "/a/2.jpg" to true))
        store.setMarks(one, mapOf("/a/1.jpg" to null, "/a/2.jpg" to false))
        store.setMarks(two, mapOf("/a/2.jpg" to true))

        assertEquals(mapOf("/a/2.jpg" to false), store.marks(one))
        assertEquals(mapOf("/a/2.jpg" to true), store.marks(two))
    }

    @Test
    fun deletingASessionDeletesItsChoices() = runBlocking {
        val id = store.create("A", listOf("/a"), setOf(MediaType.PHOTO))
        store.setMarks(id, mapOf("/a/1.jpg" to false))

        store.delete(id)

        assertEquals(emptyMap<String, Boolean>(), store.marks(id))
        assertEquals(emptyList<Any>(), store.sessions.first())
    }

    @Test
    fun deletedFilesAreForgottenInEverySession() = runBlocking {
        val one = store.create("A", listOf("/a"), setOf(MediaType.PHOTO))
        val two = store.create("B", listOf("/a"), setOf(MediaType.PHOTO))
        store.setMarks(one, mapOf("/a/1.jpg" to false, "/a/2.jpg" to true))
        store.setMarks(two, mapOf("/a/1.jpg" to false))

        store.forget(listOf("/a/1.jpg"))

        assertEquals(mapOf("/a/2.jpg" to true), store.marks(one))
        assertEquals(emptyMap<String, Boolean>(), store.marks(two))
    }

    @Test
    fun dismissedPairsAreSharedAndStoredOnce() = runBlocking {
        val pair = DismissedPair.of(100, 7, 200, 9)

        store.dismiss(listOf(pair, DismissedPair.of(200, 9, 100, 7)))

        assertEquals(setOf(pair), store.dismissed())
    }
}
