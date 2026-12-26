package org.rafee_m.photo

import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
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
import org.rafee_m.photo.core.session.UniversalPlacement
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.picker.FolderSort
import org.rafee_m.photo.feature.organizer.picker.NewSessionState
import org.rafee_m.photo.feature.organizer.picker.NewSessionViewModel
import org.rafee_m.photo.feature.organizer.picker.PickerSort
import org.rafee_m.photo.feature.organizer.picker.PickerStep
import org.rafee_m.photo.feature.organizer.picker.StepFolder

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class NewSessionViewModelTest {
    private class FakeLibrary : MediaLibrary {
        val tree = mapOf(
            "/sd" to listOf(folder("/sd/DCIM"), photo("/sd/top.jpg")),
            "/sd/DCIM" to listOf(folder("/sd/DCIM/Camera"), photo("/sd/DCIM/a.jpg")),
            "/sd/DCIM/Camera" to listOf(photo("/sd/DCIM/Camera/b.jpg")),
            // As the library lists them: folders first, then by name.
            "/sd/Pics" to listOf(
                folder("/sd/Pics/Old"),
                photo("/sd/Pics/a.jpg").copy(sizeBytes = 1),
                photo("/sd/Pics/b.jpg").copy(sizeBytes = 9),
            ),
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

        /** While set, a scan waits for it. */
        var scanGate: CompletableDeferred<Unit>? = null
        var scanStopped = false

        override suspend fun scan(setup: SessionSetup): List<SessionItem> {
            scanned = setup
            try {
                scanGate?.await()
            } catch (stop: CancellationException) {
                scanStopped = true
                throw stop
            }
            return found
        }
    }

    private val library = FakeLibrary()
    private val stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
    private val store = stores.sessions
    private val folders = stores.folders
    private lateinit var viewModel: NewSessionViewModel

    /** Screens opened by the test, closed after it. */
    private val opened = mutableListOf<NewSessionViewModel>()

    /** The main thread while a test holds it: it runs only in [runMainUntil]. */
    private var heldMain: TestDispatcher? = null

    private fun runMainUntil(done: () -> Boolean) = runBlocking {
        withTimeout(TIMEOUT_MILLIS) {
            while (!done()) {
                heldMain?.scheduler?.runCurrent()
                delay(5)
            }
        }
    }

    private fun picker(
        placement: UniversalPlacement = UniversalPlacement.END,
        sort: SortChoice = SortChoice.NEWEST,
    ) = NewSessionViewModel(library, store, folders, placement, sort).also { opened += it }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = picker()
        viewModel.refresh()
    }

    @Test
    fun theSessionStartsInTheOrderFromTheSettingsWhateverOrderTheListIsIn() {
        val custom = picker(sort = SortChoice.OLDEST)
        custom.toggle(folder("/sd/DCIM"))
        custom.setSort(PickerSort.LARGEST)

        custom.next()

        assertEquals(SortChoice.OLDEST.order, library.scanned!!.sort)
    }

    @Test
    fun theOrderSortsTheOpenFolderAndEveryFolderOpenedAfter() {
        viewModel.openRoot(library.roots().single())
        viewModel.open(folder("/sd/Pics"))
        assertEquals(PickerSort.NAME_AZ, viewModel.state.value.sort)
        assertEquals(listOf("Old", "a.jpg", "b.jpg"), viewModel.state.value.entries.map { it.name })

        viewModel.setSort(PickerSort.LARGEST)
        assertEquals(listOf("Old", "b.jpg", "a.jpg"), viewModel.state.value.entries.map { it.name })

        viewModel.up()
        viewModel.open(folder("/sd/Pics"))
        assertEquals(PickerSort.LARGEST, viewModel.state.value.sort)
        assertEquals(listOf("Old", "b.jpg", "a.jpg"), viewModel.state.value.entries.map { it.name })
    }

    /** Waits for a state matching [condition]: the folder store answers on Room's own thread. */
    private fun awaitState(condition: (NewSessionState) -> Boolean): NewSessionState = runBlocking {
        withTimeout(TIMEOUT_MILLIS) { viewModel.state.first(condition) }
    }

    /** Picks /sd/DCIM and goes on to the folder step, once the stored universal folders are shown. */
    private fun toFolderStep(universal: Int = 0) {
        viewModel.toggle(folder("/sd/DCIM"))
        viewModel.next()
        awaitState { it.step == PickerStep.FOLDERS && it.folderStep.universal.size == universal }
    }

    /** Starts the scanned session: the new id. */
    private fun start(): Long {
        val created = CompletableDeferred<Long>()
        viewModel.start { created.complete(it) }
        return runBlocking { withTimeout(TIMEOUT_MILLIS) { created.await() } }
    }

    private fun trayOf(id: Long) = runBlocking { folders.sessionFolders(id).first().map { it.name } }

    private fun universalNames() = runBlocking { folders.universalFolders().map { it.name } }

    /** Cats was used in an earlier session; Family and Trips are universal, in that order. */
    private fun storedFolders() = runBlocking {
        folders.add("/sd/Cats")
        folders.setUniversalPaths(listOf("/sd/Family", "/sd/Trips"))
    }

    @After
    fun tearDown() {
        // Waited for: Room's threads still send the screens' work to the main dispatcher, which would meet its reset.
        opened.forEach { it.viewModelScope.cancel() }
        runMainUntil { opened.all { it.viewModelScope.coroutineContext.job.isCompleted } }
        Dispatchers.resetMain()
    }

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
        val created = CompletableDeferred<Long>()

        viewModel.next()
        assertEquals(PickerStep.FOLDERS, viewModel.state.value.step)
        viewModel.start { created.complete(it) }

        // The store writes on Room's own thread; wait for the result.
        val id = runBlocking { withTimeout(TIMEOUT_MILLIS) { created.await() } }
        val setup = library.scanned!!
        assertEquals(listOf("/sd/DCIM", "/sd/top.jpg"), setup.sources)
        assertEquals(setOf(MediaType.PHOTO), setup.mediaTypes)
        assertEquals("newest first without a setting", SortChoice.NEWEST.order, setup.sort)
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
    fun onlyTheUniversalFoldersAreOfferedUntickedNotFoldersOfEarlierSessions() {
        storedFolders()
        toFolderStep(universal = 2)
        val step = viewModel.state.value.folderStep
        assertEquals(listOf("Family", "Trips"), step.universal.map { it.name })
        assertTrue(step.universal.none { it.ticked })
        assertEquals(emptyList<StepFolder>(), step.selected)
    }

    @Test
    fun skippingGivesNoFolderNotEvenTheUniversalOnes() {
        storedFolders()
        toFolderStep(universal = 2)
        assertEquals(emptyList<String>(), trayOf(start()))
    }

    @Test
    fun selectAllUniversalStartsWithEveryUniversalFolder() {
        storedFolders()
        toFolderStep(universal = 2)
        viewModel.tickAllFolders(universal = true, ticked = true)
        assertEquals(listOf("Family", "Trips"), trayOf(start()))
    }

    @Test
    fun startingGivesExactlyTheTickedFoldersWithTheUniversalOnesAtTheirPlace() {
        storedFolders()
        toFolderStep(universal = 2)
        viewModel.addFolders(listOf("/sd/Dogs", "/sd/Apes"))
        viewModel.toggleFolder("/sd/Trips")
        viewModel.toggleFolder("/sd/Apes")
        assertEquals(listOf("Dogs", "Trips"), trayOf(start()))
    }

    @Test
    fun universalFoldersCanGoAtTheStart() {
        storedFolders()
        viewModel = picker(UniversalPlacement.START)
        viewModel.refresh()
        toFolderStep(universal = 2)
        viewModel.addFolders(listOf("/sd/Dogs"))
        viewModel.toggleFolder("/sd/Family")
        assertEquals(listOf("Family", "Dogs"), trayOf(start()))
    }

    @Test
    fun pickedFoldersReachTheLibraryOnlyWhenTheSessionStarts() {
        toFolderStep()
        viewModel.addFolders(listOf("/sd/New"))
        assertEquals(listOf("New"), viewModel.state.value.folderStep.selected.map { it.name })
        assertEquals(emptyList<String>(), runBlocking { folders.folders.first() }.map { it.name })
        assertEquals(listOf("New"), trayOf(start()))
    }

    @Test
    fun universalChangesAreStoredOnlyWhenSaved() {
        storedFolders()
        toFolderStep(universal = 2)
        viewModel.addFolders(listOf("/sd/Dogs"))
        viewModel.starFolder("/sd/Dogs")
        viewModel.reorderUniversal(listOf("/sd/Trips", "/sd/Dogs", "/sd/Family"))
        assertTrue(viewModel.state.value.folderStep.universalChanged)
        assertEquals(listOf("Family", "Trips"), universalNames())

        viewModel.saveUniversal()

        assertFalse(viewModel.state.value.folderStep.universalChanged)
        runBlocking {
            withTimeout(TIMEOUT_MILLIS) { folders.universal.first { it.size == 3 } }
        }
        assertEquals(listOf("Trips", "Dogs", "Family"), universalNames())
    }

    @Test
    fun unsavedUniversalChangesAreLostWhenTheSessionStarts() {
        storedFolders()
        toFolderStep(universal = 2)
        viewModel.unstarFolder("/sd/Family")
        viewModel.toggleFolder("/sd/Family")
        viewModel.removeFolder("/sd/Trips")
        assertEquals(listOf("Family"), trayOf(start()))
        assertEquals(listOf("Family", "Trips"), universalNames())
    }

    /** Photos without a date in the index are opened: with thousands of them a scan can take a while. */
    @Test
    fun backStopsTheScanAndStaysInTheFolder() {
        viewModel.openRoot(library.roots().single())
        viewModel.toggle(folder("/sd/DCIM"))
        library.scanGate = CompletableDeferred()
        viewModel.next()
        assertTrue(viewModel.state.value.creating)

        assertTrue(viewModel.up())

        assertTrue("the reading stops too", library.scanStopped)
        val state = viewModel.state.value
        assertEquals(false to PickerStep.SOURCES, state.creating to state.step)
        assertEquals("/sd" to listOf("/sd/DCIM"), state.folder to state.selected.map { it.path })
        library.scanGate = null
        viewModel.next()
        assertEquals(PickerStep.FOLDERS, viewModel.state.value.step)
    }

    /** Going on with the old choice would make a session of something the user just unticked. */
    @Test
    fun anotherChoiceStopsTheScan() {
        val changes = listOf<NewSessionViewModel.() -> Unit>(
            { toggle(folder("/sd/Pics")) },
            { setMediaType(MediaType.VIDEO, included = false) },
        )
        viewModel.toggle(folder("/sd/DCIM"))
        for (change in changes) {
            library.scanGate = CompletableDeferred()
            library.scanStopped = false
            viewModel.next()
            viewModel.change()
            assertTrue(library.scanStopped)
            assertFalse(viewModel.state.value.creating)
            assertEquals(PickerStep.SOURCES, viewModel.state.value.step)
        }
    }

    @Test
    fun backWhileTheSessionIsBeingCreatedIsIgnored() {
        toFolderStep()
        // The main thread is held: the write cannot report back, so the session is surely still being created.
        heldMain = StandardTestDispatcher().also { Dispatchers.setMain(it) }
        val created = CompletableDeferred<Long>()
        viewModel.start { created.complete(it) }
        assertTrue(viewModel.state.value.creating)

        viewModel.up()

        assertEquals(PickerStep.FOLDERS, viewModel.state.value.step)
        runMainUntil { created.isCompleted }
    }

    @Test
    fun theSortAndUpWorkInTheFolderStep() {
        toFolderStep()
        viewModel.addFolders(listOf("/sd/Zoo", "/sd/Apes"))
        viewModel.sortFolders(FolderSort.NAME_ASC)
        assertEquals(listOf("Apes", "Zoo"), viewModel.state.value.folderStep.selected.map { it.name })
        viewModel.reorderSelected(listOf("/sd/Zoo", "/sd/Apes"))
        assertEquals(FolderSort.MANUAL, viewModel.state.value.folderStep.sort)

        assertTrue(viewModel.up())

        assertEquals(PickerStep.SOURCES, viewModel.state.value.step)
        assertEquals(listOf("/sd/DCIM"), viewModel.state.value.selected.map { it.path })
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L

        fun folder(path: String) = FolderEntry(path, path.substringAfterLast('/'), type = null)
        fun photo(path: String) = FolderEntry(path, path.substringAfterLast('/'), MediaType.PHOTO, 10)
    }
}
