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
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FolderCheck
import org.rafee_m.photo.core.data.FolderProblem
import org.rafee_m.photo.core.data.SETTINGS_FILE_NAME
import org.rafee_m.photo.core.data.openSettingsDataStore
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.dedup.DedupSettingsStore
import org.rafee_m.photo.feature.dedup.locations.SearchLocationsScreen
import org.rafee_m.photo.feature.dedup.locations.SearchLocationsTestTags
import org.rafee_m.photo.feature.dedup.locations.SearchLocationsViewModel
import java.io.File
import java.nio.file.Files

/** Settings → Find Duplicates → Predefined search locations: the rules on a real settings file, and the screen. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SearchLocationsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val dir: File = Files.createTempDirectory("settings").toFile()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val store = DedupSettingsStore(openSettingsDataStore(File(dir, SETTINGS_FILE_NAME).toOkioPath(), scope))

    private var problems by mutableStateOf(emptyMap<String, FolderProblem>())
    private val folders = FolderCheck { paths -> problems.filterKeys { it in paths } }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        // DataStore frees the file only once its scope has finished, not when cancel() returns.
        runBlocking { scope.coroutineContext.job.cancelAndJoin() }
        dir.deleteRecursively()
    }

    /** Waits until the stored list is [paths] (writes run on DataStore's own thread). */
    private fun awaitStored(vararg paths: String) = runBlocking {
        withTimeout(TIMEOUT_MILLIS) { store.searchLocations.first { it == paths.toList() } }
    }

    @Test
    fun pickedFoldersAreAddedAtTheEndReorderedAndRemoved() {
        val viewModel = SearchLocationsViewModel(store, folders)
        viewModel.add(listOf("/sd/Dogs", "/sd/Cats"))
        awaitStored("/sd/Dogs", "/sd/Cats")
        viewModel.add(listOf("/sd/Cats", "/sd/Trips", "/sd/Trips")) // Cats is already there; Trips picked twice
        awaitStored("/sd/Dogs", "/sd/Cats", "/sd/Trips")
        viewModel.reorder(listOf("/sd/Trips", "/sd/Dogs", "/sd/Cats"))
        awaitStored("/sd/Trips", "/sd/Dogs", "/sd/Cats")
        viewModel.remove("/sd/Dogs")
        awaitStored("/sd/Trips", "/sd/Cats")
        val shown = runBlocking { withTimeout(TIMEOUT_MILLIS) { viewModel.locations.first { it?.size == 2 } } }
        assertEquals(listOf("/sd/Trips", "/sd/Cats"), shown)
    }

    @Test
    fun twoQuickChangesAreBothKept() {
        val viewModel = SearchLocationsViewModel(store, folders)
        viewModel.add(listOf("/sd/Cats"))
        viewModel.add(listOf("/sd/Dogs")) // before the first write has finished
        awaitStored("/sd/Cats", "/sd/Dogs") // both kept, in the order made
    }

    @Test
    fun aReorderOfALocationListThatChangedMeanwhileIsIgnored() {
        val viewModel = SearchLocationsViewModel(store, folders)
        viewModel.add(listOf("/sd/Cats", "/sd/Dogs"))
        awaitStored("/sd/Cats", "/sd/Dogs")
        viewModel.remove("/sd/Cats")
        viewModel.reorder(listOf("/sd/Dogs", "/sd/Cats")) // made on the old list: would bring Cats back
        awaitStored("/sd/Dogs")
        runBlocking { delay(SETTLE_MILLIS) }
        assertEquals(listOf("/sd/Dogs"), runBlocking { store.searchLocations.first() })
    }

    @Test
    fun foldersNoLongerThereAreFoundAndLookedForAgain() = runBlocking {
        problems = mapOf("/sd/Cats" to FolderProblem.NOT_FOUND)
        val viewModel = SearchLocationsViewModel(store, folders)
        val reading = launch(Dispatchers.Unconfined) { viewModel.problems.collect {} } // the screen is shown
        viewModel.add(listOf("/sd/Cats", "/sd/Dogs"))
        withTimeout(TIMEOUT_MILLIS) { viewModel.problems.first { it == problems } }

        problems = mapOf("/sd/Dogs" to FolderProblem.NO_STORAGE)
        viewModel.look()
        withTimeout(TIMEOUT_MILLIS) { viewModel.problems.first { it == problems } }
        reading.cancel()
    }

    private var shown by mutableStateOf(emptyList<String>())
    private val events = mutableListOf<String>()

    private fun showScreen() {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                SearchLocationsScreen(
                    locations = shown,
                    problems = problems,
                    onBack = {},
                    onAdd = { events += "add" },
                    onRemove = { events += "remove $it" },
                    onReorder = { events += "reorder $it" },
                )
            }
        }
    }

    @Test
    fun theScreenListsTheLocationsAndReportsEachAction() {
        shown = listOf("/sd/DCIM/Camera", "/sd/WhatsApp")
        showScreen()
        composeRule.onNodeWithText("Camera").assertIsDisplayed()
        composeRule.onNodeWithText("/sd/DCIM/Camera").assertIsDisplayed()
        composeRule.onNodeWithTag(SearchLocationsTestTags.remove("/sd/WhatsApp")).performClick()
        composeRule.onNodeWithTag(SearchLocationsTestTags.handle("/sd/DCIM/Camera"))
            .performCustomAccessibilityActionWithLabel("Move Camera down")
        composeRule.onNodeWithTag(SearchLocationsTestTags.ADD).performScrollTo().performClick()
        assertEquals(listOf("remove /sd/WhatsApp", "reorder [/sd/WhatsApp, /sd/DCIM/Camera]", "add"), events)
    }

    @Test
    fun aMissingFolderSaysWhyAndKeepsItsPathToTellWhichOneItIs() {
        shown = listOf("/sd/Cats", "/sd/Dogs", "/sd/Trips")
        problems = mapOf("/sd/Cats" to FolderProblem.NOT_FOUND, "/sd/Trips" to FolderProblem.NO_STORAGE)
        showScreen()
        composeRule.onNodeWithText("Folder not found").assertIsDisplayed()
        composeRule.onNodeWithText("Storage not connected").assertIsDisplayed()
        composeRule.onNodeWithText("/sd/Cats").assertIsDisplayed()
        composeRule.onNodeWithTag(SearchLocationsTestTags.remove("/sd/Cats")).performClick()
        assertEquals(listOf("remove /sd/Cats"), events)
    }

    @Test
    fun withoutLocationsTheScreenSaysWhatTheyAreFor() {
        showScreen()
        composeRule.onNodeWithText("None yet. Add the folders you check often.").assertIsDisplayed()
        composeRule.onNodeWithTag(SearchLocationsTestTags.ADD).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
        const val SETTLE_MILLIS = 300L
    }
}
