package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersScreen
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersState
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersTestTags
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersViewModel

/** Choosing and ordering the universal folders: the rules on the real store, and the screen. */
@RunWith(AndroidJUnit4::class)
class UniversalFoldersTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
    private val folders = stores.folders

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun universalNames() = runBlocking { folders.universal.first().map { it.name } }

    /** Waits until the store's universal folders are [names] (writes run on Room's own thread). */
    private fun awaitUniversal(vararg names: String) = runBlocking {
        withTimeout(TIMEOUT_MILLIS) { folders.universal.first { list -> list.map { it.name } == names.toList() } }
    }

    @Test
    fun foldersAreAddedAtTheEndMovedAndRemoved() {
        val (cats, dogs, trips) = runBlocking { listOf("Cats", "Dogs", "Trips").map { folders.add("/sd/$it") } }
        val viewModel = UniversalFoldersViewModel(folders)
        viewModel.add(dogs.id)
        awaitUniversal("Dogs")
        viewModel.add(cats.id)
        awaitUniversal("Dogs", "Cats")
        viewModel.move(cats.id, by = -1)
        awaitUniversal("Cats", "Dogs")
        viewModel.move(cats.id, by = -1) // already first: nothing changes
        viewModel.add(trips.id)
        awaitUniversal("Cats", "Dogs", "Trips")
        viewModel.remove(dogs.id)
        awaitUniversal("Cats", "Trips")
        val state = runBlocking { withTimeout(TIMEOUT_MILLIS) { viewModel.state.first { it?.universal?.size == 2 } } }
        assertEquals(listOf("Cats", "Trips"), state!!.universal.map { it.name })
        assertEquals("the others, in the order they were added", listOf("Dogs"), state.others.map { it.name })
        assertEquals(listOf("Cats", "Trips"), universalNames())
    }

    @Test
    fun twoQuickChangesAreBothKept() {
        val (cats, dogs) = runBlocking { listOf("Cats", "Dogs").map { folders.add("/sd/$it") } }
        val viewModel = UniversalFoldersViewModel(folders)
        viewModel.add(cats.id)
        viewModel.add(dogs.id) // before the first write has finished
        awaitUniversal("Cats", "Dogs") // both kept, in the order tapped
    }

    @Test
    fun aRemovedFolderIsNeverShownAsUniversalAmongTheOthers() {
        val cats = runBlocking { folders.add("/sd/Cats") }
        val viewModel = UniversalFoldersViewModel(folders)
        viewModel.add(cats.id)
        awaitUniversal("Cats")
        val seen = mutableListOf<UniversalFoldersState>()
        val collecting = kotlinx.coroutines.CoroutineScope(Dispatchers.Unconfined).launch {
            viewModel.state.collect { it?.let(seen::add) }
        }
        viewModel.remove(cats.id)
        runBlocking { withTimeout(TIMEOUT_MILLIS) { viewModel.state.first { it?.others?.size == 1 } } }
        collecting.cancel()
        assertEquals(emptyList<TargetFolder>(), seen.flatMap { it.others }.filter { it.universal })
    }

    private var state by mutableStateOf(UniversalFoldersState(emptyList(), emptyList()))
    private val events = mutableListOf<String>()

    private fun showScreen() {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                UniversalFoldersScreen(
                    state = state,
                    onBack = {},
                    onAdd = { events += "add $it" },
                    onRemove = { events += "remove $it" },
                    onMove = { id, by -> events += "move $id $by" },
                )
            }
        }
    }

    private fun folder(id: Long, name: String, universal: Boolean) = TargetFolder(id, "/sd/$name", name, 0, universal)

    @Test
    fun theScreenListsUniversalFoldersFirstAndReportsEachAction() {
        state = UniversalFoldersState(
            universal = listOf(folder(1, "Family", true), folder(2, "Cats", true)),
            others = listOf(folder(3, "Trips", false)),
        )
        showScreen()
        composeRule.onNodeWithText("Family").assertIsDisplayed()
        composeRule.onNodeWithTag(UniversalFoldersTestTags.moveUp(1)).assertIsNotEnabled()
        composeRule.onNodeWithTag(UniversalFoldersTestTags.moveDown(2)).assertIsNotEnabled()
        composeRule.onNodeWithTag(UniversalFoldersTestTags.moveDown(1)).performClick()
        composeRule.onNodeWithTag(UniversalFoldersTestTags.moveUp(2)).performClick()
        composeRule.onNodeWithTag(UniversalFoldersTestTags.remove(1)).performClick()
        composeRule.onNodeWithTag(UniversalFoldersTestTags.add(3)).performClick()
        assertEquals(listOf("move 1 1", "move 2 -1", "remove 1", "add 3"), events)
    }

    @Test
    fun aSingleUniversalFolderCannotBeMoved() {
        state = UniversalFoldersState(universal = listOf(folder(1, "Family", true)), others = emptyList())
        showScreen()
        composeRule.onNodeWithTag(UniversalFoldersTestTags.moveUp(1)).assertIsNotEnabled()
        composeRule.onNodeWithTag(UniversalFoldersTestTags.moveDown(1)).assertIsNotEnabled()
    }

    @Test
    fun withoutAnyFolderTheScreenSaysWhereTheyComeFrom() {
        showScreen()
        composeRule.onNodeWithText("No folders yet", substring = true).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
