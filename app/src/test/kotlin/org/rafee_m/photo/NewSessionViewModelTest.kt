package org.rafee_m.photo

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.SortField
import org.rafee_m.photo.core.session.UniversalPlacement
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.picker.NewSessionState
import org.rafee_m.photo.feature.organizer.picker.NewSessionViewModel
import org.rafee_m.photo.feature.organizer.picker.PickerStep

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class NewSessionViewModelTest {
    private class FakeLibrary : MediaLibrary {
        val tree = mapOf(
            "/sd" to listOf(folder("/sd/DCIM"), photo("/sd/top.jpg")),
            "/sd/DCIM" to listOf(folder("/sd/DCIM/Camera"), photo("/sd/DCIM/a.jpg")),
            "/sd/DCIM/Camera" to listOf(photo("/sd/DCIM/Camera/b.jpg")),
        )
        var scanned: SessionSetup? = null
        var found = listOf(SessionItem(0, "/sd/top.jpg", "top.jpg", 1, 1, 1, MediaType.PHOTO))

        /** While set, listing a folder waits for it (a slow folder). */
        var gate: CompletableDeferred<Unit>? = null

        override fun roots() = listOf(StorageRoot("/sd", "", removable = false))
        override suspend fun list(folder: String): List<FolderEntry> {
            gate?.await()
            return tree[folder].orEmpty()
        }
        override suspend fun scan(setup: SessionSetup) = found.also { scanned = setup }
    }

    private val library = FakeLibrary()
    private val stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
    private val store = stores.sessions
    private val folders = stores.folders
    private lateinit var viewModel: NewSessionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = NewSessionViewModel(library, store, folders, UniversalPlacement.END)
        viewModel.refresh()
    }

    @Test
    fun theOrderStartsAtTheDefaultFromTheSettings() {
        val custom = NewSessionViewModel(library, store, folders, UniversalPlacement.END, SortChoice.OLDEST)
        assertEquals(SortChoice.OLDEST, custom.state.value.sort)
        assertEquals("newest first without a setting", SortChoice.NEWEST, viewModel.state.value.sort)
    }

    /** Waits for a state matching [condition]: the folder store answers on Room's own thread. */
    private fun awaitState(condition: (NewSessionState) -> Boolean): NewSessionState = runBlocking {
        withTimeout(TIMEOUT_MILLIS) { viewModel.state.first(condition) }
    }

    /** Picks /sd/DCIM, goes on to the folder step, starts (with or without universal folders): the new id. */
    private fun startWith(includeUniversal: Boolean, vararg folderIds: Long): Long {
        viewModel.toggle(folder("/sd/DCIM"))
        viewModel.next()
        awaitState { it.step == PickerStep.FOLDERS && it.knownFolders.size == KNOWN_FOLDERS }
        folderIds.forEach { viewModel.toggleFolder(it) }
        val created = CompletableDeferred<Long>()
        viewModel.start(includeUniversal) { created.complete(it) }
        return runBlocking { withTimeout(TIMEOUT_MILLIS) { created.await() } }
    }

    private fun trayOf(id: Long) = runBlocking { folders.sessionFolders(id).first().map { it.name } }

    /** Cats, Dogs and Trips are known; Trips is universal. */
    private fun knownFolders(): Triple<Long, Long, Long> = runBlocking {
        val cats = folders.add("/sd/Cats").id
        val dogs = folders.add("/sd/Dogs").id
        val trips = folders.add("/sd/Trips").id
        folders.setUniversal(listOf(trips))
        Triple(cats, dogs, trips)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun whileAFolderLoadsTheFolderLeftIsNoLongerListed() {
        viewModel.openRoot(library.roots().single())
        val slow = CompletableDeferred<Unit>()
        library.gate = slow

        viewModel.open(folder("/sd/DCIM"))
        // Showing the previous folder's rows under the new folder's name would let a tap act on the wrong item.
        val loading = viewModel.state.value
        assertEquals("/sd/DCIM", loading.folder)
        assertTrue(loading.loading)
        assertEquals(emptyList<FolderEntry>(), loading.entries)

        slow.complete(Unit)
        assertEquals(listOf("Camera", "a.jpg"), viewModel.state.value.entries.map { it.name })
        assertFalse(viewModel.state.value.loading)
    }

    @Test
    fun browsesIntoFoldersAndBackUpToTheRootList() {
        viewModel.openRoot(library.roots().single())
        viewModel.open(folder("/sd/DCIM"))
        viewModel.open(folder("/sd/DCIM/Camera"))
        assertEquals(listOf("DCIM", "Camera"), viewModel.state.value.trail)

        viewModel.openTrail(0)
        assertEquals("/sd/DCIM", viewModel.state.value.folder)
        assertEquals(listOf("Camera", "a.jpg"), viewModel.state.value.entries.map { it.name })

        assertTrue(viewModel.up())
        assertEquals("/sd", viewModel.state.value.folder)
        assertTrue(viewModel.up())
        assertNull(viewModel.state.value.folder)
        assertFalse("at the list of roots, back leaves the screen", viewModel.up())
    }

    @Test
    fun tickingAFolderIncludesWhatIsInsideAndReplacesItemsTickedThere() {
        viewModel.openRoot(library.roots().single())
        viewModel.toggle(photo("/sd/DCIM/a.jpg"))
        viewModel.toggle(folder("/sd/DCIM"))

        val state = viewModel.state.value
        assertEquals(listOf("/sd/DCIM"), state.selected.map { it.path })
        assertTrue(state.isIncluded("/sd/DCIM/Camera/b.jpg"))
        assertFalse("a sibling with the same prefix is not inside", state.isIncluded("/sd/DCIM2/x.jpg"))

        viewModel.toggle(folder("/sd/DCIM"))
        assertTrue(viewModel.state.value.selected.isEmpty())
    }

    @Test
    fun nextScansWithTheChosenOptionsAndStartSavesTheSession() {
        viewModel.toggle(folder("/sd/DCIM"))
        viewModel.toggle(photo("/sd/top.jpg"))
        viewModel.setMediaType(MediaType.VIDEO, included = false)
        viewModel.setSort(SortChoice.LARGEST)
        val created = CompletableDeferred<Long>()

        viewModel.next()
        assertEquals(PickerStep.FOLDERS, viewModel.state.value.step)
        viewModel.start(includeUniversal = true) { created.complete(it) }

        // The store writes on Room's own thread; wait for the result.
        val id = runBlocking { withTimeout(TIMEOUT_MILLIS) { created.await() } }
        val setup = library.scanned!!
        assertEquals(listOf("/sd/DCIM", "/sd/top.jpg"), setup.sources)
        assertEquals(setOf(MediaType.PHOTO), setup.mediaTypes)
        assertEquals(SortField.SIZE, setup.sort.field)
        assertEquals("DCIM +1", setup.name)
        val saved = runBlocking { store.load(id) }!!
        assertEquals(listOf("top.jpg"), saved.items.map { it.name })
        assertFalse(viewModel.state.value.creating)
    }

    @Test
    fun anEmptyResultCreatesNoSessionAndSaysSo() {
        library.found = emptyList()
        viewModel.toggle(folder("/sd/DCIM"))
        var created: Long? = null

        viewModel.next()

        assertNull(created)
        assertTrue(viewModel.state.value.foundNothing)
        assertEquals(PickerStep.SOURCES, viewModel.state.value.step)
        assertTrue(runBlocking { store.sessions.first() }.isEmpty())
    }

    @Test
    fun cannotGoOnWithoutASelectionOrWithoutAnyMediaType() {
        assertFalse(viewModel.state.value.canContinue)
        viewModel.toggle(folder("/sd/DCIM"))
        assertTrue(viewModel.state.value.canContinue)
        viewModel.setMediaType(MediaType.PHOTO, included = false)
        viewModel.setMediaType(MediaType.VIDEO, included = false)
        assertFalse(viewModel.state.value.canContinue)
    }

    @Test
    fun theChosenFoldersAreTheSessionsTrayWithTheUniversalOnesAtTheEnd() {
        val (cats, dogs, _) = knownFolders()
        val id = startWith(includeUniversal = true, dogs, cats)
        assertEquals(listOf("Dogs", "Cats", "Trips"), trayOf(id))
    }

    @Test
    fun startingWithoutUniversalLeavesThemOut() {
        val (cats, _, _) = knownFolders()
        assertEquals(listOf("Cats"), trayOf(startWith(includeUniversal = false, cats)))
    }

    @Test
    fun skippingGivesOnlyTheUniversalFoldersOrNone() {
        knownFolders()
        assertEquals(listOf("Trips"), trayOf(startWith(includeUniversal = true)))
        viewModel = NewSessionViewModel(library, store, folders, UniversalPlacement.END) // a new start
        assertEquals(emptyList<String>(), trayOf(startWith(includeUniversal = false)))
    }

    @Test
    fun universalFoldersCanGoAtTheStart() {
        val (cats, _, _) = knownFolders()
        viewModel = NewSessionViewModel(library, store, folders, UniversalPlacement.START)
        assertEquals(listOf("Trips", "Cats"), trayOf(startWith(includeUniversal = true, cats)))
    }

    @Test
    fun aFolderAddedInTheFolderStepIsKnownAndChosen() {
        viewModel.toggle(folder("/sd/DCIM"))
        viewModel.next()

        viewModel.addFolders(listOf("/sd/New"))

        val state = awaitState { it.knownFolders.isNotEmpty() && it.chosenFolders.isNotEmpty() }
        assertEquals(listOf("New"), state.knownFolders.map { it.name })
        assertEquals(state.knownFolders.map { it.id }, state.chosenFolders)
    }

    @Test
    fun tickingAFolderTwiceUnticksItAndUpGoesBackToTheSources() {
        val (cats, _, _) = knownFolders()
        viewModel.toggle(folder("/sd/DCIM"))
        viewModel.next()
        viewModel.toggleFolder(cats)
        viewModel.toggleFolder(cats)
        assertEquals(emptyList<Long>(), viewModel.state.value.chosenFolders)

        assertTrue(viewModel.up())

        assertEquals(PickerStep.SOURCES, viewModel.state.value.step)
        assertEquals(listOf("/sd/DCIM"), viewModel.state.value.selected.map { it.path })
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
        const val KNOWN_FOLDERS = 3

        fun folder(path: String) = FolderEntry(path, path.substringAfterLast('/'), type = null)
        fun photo(path: String) = FolderEntry(path, path.substringAfterLast('/'), MediaType.PHOTO, 10)
    }
}
