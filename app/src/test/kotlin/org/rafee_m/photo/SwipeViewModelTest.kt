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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.AndroidMediaLibrary
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.Stores
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.SortField
import org.rafee_m.photo.core.session.SortOrder
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreenState
import org.rafee_m.photo.feature.organizer.swipe.SwipeState
import org.rafee_m.photo.feature.organizer.swipe.SwipeViewModel

/** The swipe screen's state holder on the real store: actions, preview strip, order changes, saving. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SwipeViewModelTest {
    private lateinit var stores: Stores
    private lateinit var sessions: LiveSessions
    private var id = 0L

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        stores = openStores(context, inMemory = true)
        sessions = LiveSessions(stores.sessions, MainScope(), saveDelayMillis = 0)
        id = runBlocking {
            stores.sessions.create(
                SessionSetup("s", listOf("/sd"), sort = SortOrder(SortField.DATE_TAKEN, ascending = true)),
                (1..6).map {
                    SessionItem(0, "/sd/$it.jpg", "$it.jpg", it * 10L, it.toLong(), it.toLong(), MediaType.PHOTO)
                },
            )
        }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = SwipeViewModel(
        sessions,
        stores.folders,
        AndroidMediaLibrary(ApplicationProvider.getApplicationContext()),
        id,
    )

    /**
     * Waits for a loaded state matching [condition]. In these tests the database answers on its own thread and the
     * test dispatcher continues there, so a state is awaited rather than read once (the app runs on the main thread).
     */
    private fun SwipeViewModel.ready(condition: (SwipeState) -> Boolean = { true }): SwipeState = runBlocking {
        withTimeout(TIMEOUT_MILLIS) {
            state.first { it is SwipeScreenState.Ready && condition(it.state) } as SwipeScreenState.Ready
        }.state
    }

    @Test
    fun actionsUpdateCountsCurrentItemAndPreload() {
        val vm = viewModel()
        assertEquals("1.jpg", vm.ready().current?.name)
        // Enough cards for the largest preload setting (the screen takes as many as the current setting asks).
        assertEquals(listOf("2.jpg", "3.jpg", "4.jpg", "5.jpg"), vm.ready().upcoming.map { it.name })

        vm.keep()
        vm.delete()
        vm.skip()
        vm.undo()

        val state = vm.ready { it.undecided == 4 && it.current?.name == "3.jpg" }
        assertEquals("3.jpg", state.current?.name)
        assertEquals(1 to 1, state.kept to state.deleted)
        assertEquals(4, state.undecided)
    }

    @Test
    fun skipIsOfferedUntilOnlyOnePhotoIsLeft() {
        val vm = viewModel()
        assertEquals(true, vm.ready().canSkip)
        repeat(4) { vm.keep() }
        assertEquals(true, vm.ready { it.undecided == 2 }.canSkip)
        vm.keep()
        assertEquals(false, vm.ready { it.undecided == 1 }.canSkip)
    }

    @Test
    fun stripShowsNeighboursAndJumpsToAnUndecidedOne() {
        val vm = viewModel()
        vm.ready() // the screen offers no actions before the session is loaded
        vm.keep()
        val afterKeep = vm.ready { it.kept == 1 }
        assertEquals(listOf(0, 1, 2, 3, 4, 5), afterKeep.strip.map { it.index })
        assertEquals(1, afterKeep.strip.single { it.isCurrent }.index)

        vm.jumpTo(4)

        assertEquals("5.jpg", vm.ready { it.current?.name != "2.jpg" }.current?.name)
    }

    /**
     * The strip keeps the same number of thumbnails wherever the current photo is: near the end it reaches further
     * back instead of shrinking (a short window fits on screen and cannot be scrolled).
     */
    @Test
    fun stripKeepsItsSizeOnTheLastPhoto() {
        id = runBlocking {
            stores.sessions.create(
                SessionSetup("long", listOf("/sd"), sort = SortOrder(SortField.DATE_TAKEN, ascending = true)),
                (1..40).map {
                    SessionItem(0, "/sd/$it.jpg", "$it.jpg", it * 10L, it.toLong(), it.toLong(), MediaType.PHOTO)
                },
            )
        }
        val vm = viewModel()
        val first = vm.ready().strip
        vm.jumpTo(39)

        val last = vm.ready { it.current?.name == "40.jpg" }.strip
        assertEquals(first.size, last.size)
        assertEquals((40 - first.size until 40).toList(), last.map { it.index })
    }

    @Test
    fun aDecidedPhotoTappedInTheStripIsReopenedAndTheDeckReturnsAfterwards() {
        val vm = viewModel()
        vm.ready()
        vm.keep()
        vm.keep()
        vm.ready { it.kept == 2 }

        vm.jumpTo(0)

        val reopened = vm.ready { it.current?.name == "1.jpg" }
        assertEquals(Decision.KEEP, reopened.current?.decision)
        assertEquals("3.jpg", reopened.upcoming.first().name) // the card underneath: where the deck returns
        assertEquals(true, reopened.canSkip)
        vm.delete()
        val back = vm.ready { it.current?.name == "3.jpg" }
        assertEquals(1 to 1, back.kept to back.deleted)
    }

    @Test
    fun aFinishedSessionKeepsItsStripAndUndo() {
        val vm = viewModel()
        vm.ready()
        repeat(6) { vm.keep() }

        val finished = vm.ready { it.current == null }

        // Every photo of this small session, none of them current: any can be reopened from the strip.
        assertEquals((0..5).toList(), finished.strip.map { it.index })
        assertEquals(false, finished.strip.any { it.isCurrent })
        assertEquals(true, finished.canUndo)
        vm.undo()
        assertEquals("6.jpg", vm.ready { it.current != null }.current?.name)
    }

    @Test
    fun aPhotoReopenedInAFinishedSessionCanBeMadeUndecided() {
        val vm = viewModel()
        vm.ready()
        repeat(6) { vm.keep() }
        vm.ready { it.current == null }

        vm.jumpTo(2)

        assertEquals(true, vm.ready { it.current?.name == "3.jpg" }.canSkip) // nothing else is undecided
        vm.skip()
        val undecided = vm.ready { it.undecided == 1 }
        assertEquals("3.jpg", undecided.current?.name)
        assertEquals(Decision.UNDECIDED, undecided.current?.decision)
    }

    @Test
    fun aFolderAddedInOneSessionIsNotInAnothersTray() {
        val first = viewModel()
        first.ready()
        val otherId = runBlocking {
            stores.sessions.create(
                SessionSetup("other", listOf("/sd")),
                listOf(SessionItem(0, "/sd/x.jpg", "x.jpg", 1, 1, 1, MediaType.PHOTO)),
            )
        }

        first.addFolders(listOf("/sd/Cats", "/sd/Dogs"))

        runBlocking {
            withTimeout(TIMEOUT_MILLIS) { stores.folders.sessionFolders(id).first { it.size == 2 } }
            assertEquals(listOf("Cats", "Dogs"), stores.folders.sessionFolders(id).first().map { it.name })
            assertEquals(emptyList<String>(), stores.folders.sessionFolders(otherId).first().map { it.name })
        }
    }

    @Test
    fun changingTheUniversalFoldersLeavesAnOpenSessionsTrayAlone() {
        val vm = viewModel()
        vm.ready()
        vm.addFolders(listOf("/sd/Cats", "/sd/Dogs"))
        val tray = runBlocking { withTimeout(TIMEOUT_MILLIS) { vm.folders.first { it.size == 2 } } }

        runBlocking {
            stores.folders.setUniversalPaths(listOf("/sd/Birds", "/sd/Dogs")) // one new, one already in the tray
            stores.folders.updateUniversal { ids -> ids.reversed() }
            stores.folders.updateUniversal { ids -> ids.drop(1) } // Dogs is no longer universal
        }

        runBlocking {
            assertEquals(listOf("/sd/Birds"), stores.folders.universalFolders().map { it.path }) // the writes landed
            val after = withTimeout(TIMEOUT_MILLIS) { vm.folders.first() }
            assertEquals(tray.map { it.id to it.path }, after.map { it.id to it.path })
        }
    }

    @Test
    fun removingAFolderTakesItOutOfTheTrayAndItsPhotosBackToUndecided() {
        val (cats, dogs) = runBlocking {
            stores.folders.addToSession(id, "/sd/Cats") to stores.folders.addToSession(id, "/sd/Dogs")
        }
        val vm = viewModel()
        vm.ready()
        vm.move(cats.id) // 1.jpg
        vm.move(dogs.id) // 2.jpg
        vm.move(cats.id) // 3.jpg
        vm.ready { it.moved == 3 }
        assertEquals(2, vm.pendingMovesTo(cats.id))

        vm.removeFolder(cats.id)

        val state = vm.ready { it.moved == 1 }
        assertEquals(5, state.undecided)
        assertEquals("4.jpg", state.current?.name)
        runBlocking {
            withTimeout(TIMEOUT_MILLIS) { stores.folders.sessionFolders(id).first { it.size == 1 } }
        }
        assertEquals(listOf("Dogs"), runBlocking { stores.folders.sessionFolders(id).first().map { it.name } })
    }

    @Test
    fun changingTheOrderReordersOnlyUndecidedItemsAndIsSaved() {
        val vm = viewModel()
        vm.ready()
        vm.keep() // 1.jpg stays first
        vm.ready { it.kept == 1 }
        vm.changeSort(SortChoice.LARGEST)

        val state = vm.ready { it.current?.name != "2.jpg" }
        assertEquals(SortChoice.LARGEST, state.sort)
        assertEquals("6.jpg", state.current?.name)
        vm.move(folderId = 1)
        runBlocking { sessions.acquire(id)!!.flush() }

        val saved = runBlocking { stores.sessions.load(id) }!!
        assertEquals(SortOrder(SortField.SIZE, ascending = false), saved.info.setup.sort)
        assertEquals(listOf("1.jpg", "6.jpg", "5.jpg"), saved.items.take(3).map { it.name })
        assertEquals(Decision.MOVE, saved.items[1].decision)
        assertEquals(1L, saved.items[1].targetFolderId)
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
