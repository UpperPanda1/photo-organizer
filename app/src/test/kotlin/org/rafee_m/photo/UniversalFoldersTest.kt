package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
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
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersScreen
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersTestTags
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersViewModel

/** Choosing and ordering the universal folders: the rules on the real store, and the screen. */
@OptIn(ExperimentalTestApi::class)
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

    private object Library : MediaLibrary {
        override fun roots() = listOf(StorageRoot("/sd", "", removable = false))
        override suspend fun list(folder: String) = emptyList<FolderEntry>()
        override suspend fun scan(setup: SessionSetup) = emptyList<SessionItem>()
    }

    private fun viewModel() = UniversalFoldersViewModel(folders, Library)

    @Test
    fun pickedFoldersAreAddedAtTheEndReorderedAndRemoved() {
        val viewModel = viewModel()
        viewModel.add(listOf("/sd/Dogs", "/sd/Cats"))
        awaitUniversal("Dogs", "Cats")
        viewModel.add(listOf("/sd/Cats", "/sd/Trips")) // Cats is already there
        awaitUniversal("Dogs", "Cats", "Trips")
        val ids = runBlocking { folders.universalFolders() }.associate { it.name to it.id }
        viewModel.reorder(listOf(ids.getValue("Trips"), ids.getValue("Dogs"), ids.getValue("Cats")))
        awaitUniversal("Trips", "Dogs", "Cats")
        viewModel.remove(ids.getValue("Dogs"))
        awaitUniversal("Trips", "Cats")
        val state = runBlocking { withTimeout(TIMEOUT_MILLIS) { viewModel.state.first { it?.size == 2 } } }
        assertEquals(listOf("Trips", "Cats"), state!!.map { it.name })
    }

    @Test
    fun twoQuickChangesAreBothKept() {
        val viewModel = viewModel()
        viewModel.add(listOf("/sd/Cats"))
        viewModel.add(listOf("/sd/Dogs")) // before the first write has finished
        awaitUniversal("Cats", "Dogs") // both kept, in the order made
    }

    @Test
    fun aReorderOfFoldersThatChangedMeanwhileIsIgnored() {
        val viewModel = viewModel()
        viewModel.add(listOf("/sd/Cats", "/sd/Dogs"))
        awaitUniversal("Cats", "Dogs")
        val ids = runBlocking { folders.universalFolders() }.map { it.id }
        viewModel.remove(ids[0])
        viewModel.reorder(ids.reversed()) // made on the old list: would bring Cats back
        awaitUniversal("Dogs")
        runBlocking { delay(SETTLE_MILLIS) }
        assertEquals(listOf("Dogs"), universalNames())
    }

    private var shown by mutableStateOf(emptyList<TargetFolder>())
    private val events = mutableListOf<String>()

    private fun showScreen() {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                UniversalFoldersScreen(
                    folders = shown,
                    onBack = {},
                    onAdd = { events += "add" },
                    onRemove = { events += "remove $it" },
                    onReorder = { events += "reorder $it" },
                )
            }
        }
    }

    private fun folder(id: Long, name: String) = TargetFolder(id, "/sd/$name", name, 0, universal = true)

    @Test
    fun theScreenListsOnlyUniversalFoldersAndReportsEachAction() {
        shown = listOf(folder(1, "Family"), folder(2, "Cats"))
        showScreen()
        composeRule.onNodeWithText("Family").assertIsDisplayed()
        composeRule.onNodeWithText("Other folders").assertDoesNotExist()
        composeRule.onNodeWithTag(UniversalFoldersTestTags.remove(1)).performClick()
        composeRule.onNodeWithTag(UniversalFoldersTestTags.handle(1))
            .performCustomAccessibilityActionWithLabel("Move Family down")
        composeRule.onNodeWithTag(UniversalFoldersTestTags.ADD).performScrollTo().performClick()
        assertEquals(listOf("remove 1", "reorder [2, 1]", "add"), events)
    }

    @Test
    fun withoutUniversalFoldersTheScreenSaysHowToAddThem() {
        showScreen()
        composeRule.onNodeWithText("No universal folders yet", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag(UniversalFoldersTestTags.ADD).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
        const val SETTLE_MILLIS = 300L
    }
}
