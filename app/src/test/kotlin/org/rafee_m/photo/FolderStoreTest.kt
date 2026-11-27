package org.rafee_m.photo

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup

/** Target folders: a library of every folder used, each session's own ordered row, and the universal ones. */
@RunWith(AndroidJUnit4::class)
class FolderStoreTest {
    private val stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
    private val folders = stores.folders

    private fun session(name: String) = runBlocking {
        stores.sessions.create(
            SessionSetup(name, listOf("/sd")),
            listOf(SessionItem(0, "/sd/$name.jpg", "$name.jpg", 1, 1, 1, MediaType.PHOTO)),
        )
    }

    private fun names(sessionId: Long) = runBlocking { folders.sessionFolders(sessionId).first().map { it.name } }

    @Test
    fun eachSessionHasItsOwnFolders() = runBlocking {
        val trip = session("trip")
        val pets = session("pets")

        folders.addToSession(trip, "/sd/Trips")
        folders.addToSession(pets, "/sd/Cats/")
        folders.addToSession(pets, "/sd/Dogs")

        assertEquals(listOf("Trips"), names(trip))
        assertEquals(listOf("Cats", "Dogs"), names(pets))
        assertEquals(listOf("Trips", "Cats", "Dogs"), folders.folders.first().map { it.name }) // the library
    }

    @Test
    fun aKnownFolderIsReusedAndAppearsOncePerSession() = runBlocking {
        val trip = session("trip")
        val pets = session("pets")
        val cats = folders.addToSession(trip, "/sd/Cats")

        assertEquals(cats, folders.addToSession(pets, "/sd/Cats/"))
        assertEquals(cats, folders.addToSession(pets, "/sd/Cats"))
        assertEquals(listOf("Cats"), names(pets))
        assertEquals(1, folders.folders.first().size)
    }

    @Test
    fun aSessionsFoldersCanBeSetInOneGo() = runBlocking {
        val trip = session("trip")
        val cats = folders.add("/sd/Cats")
        val dogs = folders.add("/sd/Dogs")

        folders.setSessionFolders(trip, listOf(dogs.id, cats.id))

        assertEquals(listOf("Dogs", "Cats"), names(trip))
    }

    @Test
    fun theUniversalFoldersCanBeWatchedInTheirOrder() = runBlocking {
        val cats = folders.add("/sd/Cats")
        val dogs = folders.add("/sd/Dogs")
        assertEquals(emptyList<String>(), folders.universal.first().map { it.name })
        folders.setUniversalPaths(listOf(dogs.path, cats.path))
        assertEquals(listOf("Dogs", "Cats"), folders.universal.first().map { it.name })
    }

    @Test
    fun universalFoldersCanBeSetByPathAddingNewOnesInOneStep() = runBlocking {
        val cats = folders.add("/sd/Cats")
        folders.setUniversalPaths(listOf(cats.path))
        folders.setUniversalPaths(listOf("/sd/New", "/sd/Cats"))
        assertEquals(listOf("New", "Cats"), folders.universal.first().map { it.name })
        assertEquals(listOf("Cats", "New"), folders.folders.first().map { it.name })
    }

    @Test
    fun universalFoldersHaveTheirOwnOrderAndAreMarked() = runBlocking {
        val trip = session("trip")
        val cats = folders.add("/sd/Cats")
        val dogs = folders.add("/sd/Dogs")
        folders.add("/sd/Other")

        folders.setUniversalPaths(listOf(dogs.path, cats.path))
        folders.setSessionFolders(trip, listOf(cats.id))

        assertEquals(listOf("Dogs", "Cats"), folders.universalFolders().map { it.name })
        assertEquals(listOf(true), folders.sessionFolders(trip).first().map { it.universal })
        folders.setUniversalPaths(listOf(cats.path))
        assertEquals(listOf("Cats"), folders.universalFolders().map { it.name })
    }

    @Test
    fun aFolderRemovedFromOneSessionStaysInOthersAndInTheLibrary() = runBlocking {
        val trip = session("trip")
        val pets = session("pets")
        val cats = folders.addToSession(trip, "/sd/Cats")
        folders.addToSession(trip, "/sd/Dogs")
        folders.addToSession(pets, "/sd/Cats")

        folders.removeFromSession(trip, cats.id)

        assertEquals(listOf("Dogs"), names(trip))
        assertEquals(listOf("Cats"), names(pets))
        assertEquals(listOf("Cats", "Dogs"), folders.folders.first().map { it.name })
        folders.addToSession(trip, "/sd/Cats")
        assertEquals(listOf("Dogs", "Cats"), names(trip)) // added again: at the end
    }

    @Test
    fun deletingASessionKeepsTheFoldersForOtherSessions() = runBlocking {
        val trip = session("trip")
        val pets = session("pets")
        folders.addToSession(trip, "/sd/Cats")
        folders.addToSession(pets, "/sd/Cats")

        stores.sessions.delete(trip)

        assertEquals(listOf("Cats"), names(pets))
        assertEquals(listOf("Cats"), folders.folders.first().map { it.name })
    }
}
