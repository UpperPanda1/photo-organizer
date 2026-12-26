package org.rafee_m.photo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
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
import org.rafee_m.photo.feature.dedup.locations.LocationStep
import org.rafee_m.photo.feature.dedup.locations.LocationStepActions
import org.rafee_m.photo.feature.dedup.locations.LocationStepState
import org.rafee_m.photo.feature.dedup.locations.LocationStepViewModel
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.file.Files
import org.rafee_m.photo.feature.dedup.locations.SearchLocationsTestTags as Tags

/** A new scan's step with the predefined search locations: the view model on a real settings file, and the screen. */
@RunWith(AndroidJUnit4::class)
class LocationStepTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val dir: File = Files.createTempDirectory("settings").toFile()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val store = DedupSettingsStore(openSettingsDataStore(File(dir, SETTINGS_FILE_NAME).toOkioPath(), scope))

    /** What the storage looks like: these folders are not there. */
    private var problems = emptyMap<String, FolderProblem>()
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

    private fun stored(paths: List<String>) = runBlocking { store.updateSearchLocations { paths } }

    private fun LocationStepViewModel.read(): LocationStepState =
        runBlocking { withTimeout(TIMEOUT_MILLIS) { state.first { it.read } } }

    @Test
    fun saveStoresTheListAsShownButNeverTheTicks() {
        stored(listOf("/sd/Cats", "/sd/Dogs"))
        val viewModel = LocationStepViewModel(store, folders, picked = emptyList())
        assertEquals(listOf("/sd/Cats", "/sd/Dogs"), viewModel.read().locations.map { it.path })
        viewModel.toggle("/sd/Dogs")
        viewModel.remove("/sd/Cats")
        viewModel.add(listOf("/sd/Birds"))

        viewModel.save()

        runBlocking {
            withTimeout(TIMEOUT_MILLIS) { store.searchLocations.first { it == listOf("/sd/Dogs", "/sd/Birds") } }
        }
        assertEquals(false, viewModel.state.value.changed)
        val ticked = viewModel.state.value.locations.filter { it.ticked }.map { it.path }
        assertEquals("ticks stay for this scan", listOf("/sd/Dogs", "/sd/Birds"), ticked)
    }

    @Test
    fun withoutSaveTheStoredListStaysAsItWas() {
        stored(listOf("/sd/Cats"))
        val viewModel = LocationStepViewModel(store, folders, picked = emptyList())
        viewModel.read()
        viewModel.remove("/sd/Cats")
        viewModel.add(listOf("/sd/Birds"))
        runBlocking { delay(SETTLE_MILLIS) }
        assertEquals(listOf("/sd/Cats"), runBlocking { store.searchLocations.first() })
    }

    @Test
    fun startHandsOverTheScansNameAndSourcesOnceAndNothingWithNothingToCheck() {
        stored(listOf("/sd/Cats", "/sd/Dogs"))
        val started = mutableListOf<Pair<String, List<String>>>()
        val nothing = LocationStepViewModel(store, folders, picked = emptyList())
        nothing.read()
        nothing.start { name, sources -> started.add(name to sources) }
        assertEquals(emptyList<Pair<String, List<String>>>(), started)

        val viewModel = LocationStepViewModel(store, folders, picked = listOf("/sd/DCIM"))
        viewModel.read()
        viewModel.toggle("/sd/Dogs")
        viewModel.start { name, sources -> started.add(name to sources) }
        viewModel.start { name, sources -> started.add(name to sources) } // a second tap while the scan is created
        assertEquals(listOf("DCIM +1" to listOf("/sd/DCIM", "/sd/Dogs")), started)
        assertEquals(true, viewModel.starting.value)
    }

    @Test
    fun aFolderNoLongerThereIsMarkedAndLookedForAgain() {
        problems = mapOf("/sd/Cats" to FolderProblem.NOT_FOUND, "/sd/Trips" to FolderProblem.NO_STORAGE)
        stored(listOf("/sd/Cats", "/sd/Dogs"))
        val viewModel = LocationStepViewModel(store, folders, picked = emptyList())
        viewModel.read()
        fun marks() = viewModel.state.value.locations.associate { it.path to it.problem }
        assertEquals(mapOf("/sd/Cats" to FolderProblem.NOT_FOUND, "/sd/Dogs" to null), marks())

        viewModel.add(listOf("/sd/Trips"))
        assertEquals("an added one too", FolderProblem.NO_STORAGE, marks()["/sd/Trips"])

        problems = mapOf("/sd/Dogs" to FolderProblem.NOT_FOUND) // changed in another app, then back here
        viewModel.look()
        assertEquals(mapOf("/sd/Cats" to null, "/sd/Dogs" to FolderProblem.NOT_FOUND, "/sd/Trips" to null), marks())
    }

    @Test
    fun aTickedFolderThatWentJustNowIsMarkedInsteadOfScannedWithoutAWord() {
        stored(listOf("/sd/Cats", "/sd/Dogs"))
        val started = mutableListOf<List<String>>()
        val viewModel = LocationStepViewModel(store, folders, picked = emptyList())
        viewModel.read()
        viewModel.tickAll(ticked = true)
        problems = mapOf("/sd/Cats" to FolderProblem.NO_STORAGE)

        viewModel.start { _, sources -> started.add(sources) }
        assertEquals(emptyList<List<String>>(), started)
        assertEquals(FolderProblem.NO_STORAGE, viewModel.state.value.locations.first().problem)
        assertEquals("the button works again", false, viewModel.starting.value)

        viewModel.start { _, sources -> started.add(sources) } // seen, and wanted all the same
        assertEquals(listOf(listOf("/sd/Dogs")), started)
    }

    private var shown by mutableStateOf(LocationStepState())
    private var picked by mutableStateOf(listOf("/sd/DCIM"))
    private val events = mutableListOf<String>()

    private fun showStep(fontScale: Float = 1f) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                PhotoTheme(dynamicColor = false) {
                    LocationStep(
                        state = shown,
                        picked = picked,
                        starting = false,
                        actions = LocationStepActions(
                            onBack = { events += "back" },
                            onSave = { events += "save" },
                            onToggle = { events += "toggle $it" },
                            onRemove = { events += "remove $it" },
                            onTickAll = { events += "tick all $it" },
                            onAdd = { events += "add" },
                            onStart = { events += "start" },
                        ),
                    )
                }
            }
        }
    }

    private val loaded = LocationStepState().withStored(listOf("/sd/Cats", "/sd/Dogs"))

    @Test
    fun withNothingTickedTheButtonSkipsToWhatWasPickedAndEachRowReportsItsActions() {
        shown = loaded
        showStep()
        composeRule.onNodeWithTag(Tags.SAVE).assertDoesNotExist()
        composeRule.onNodeWithTag(Tags.START).assertTextEquals("Skip").assertIsEnabled().performClick()
        composeRule.onNodeWithTag(Tags.row("/sd/Cats")).performClick() // the whole row ticks it
        composeRule.onNodeWithTag(Tags.remove("/sd/Dogs")).performClick()
        composeRule.onNodeWithTag(Tags.SELECT_ALL).assertTextEquals("Select all").performClick()
        composeRule.onNodeWithTag(Tags.ADD).performScrollTo().performClick()
        assertEquals(listOf("start", "toggle /sd/Cats", "remove /sd/Dogs", "tick all true", "add"), events)
    }

    @Test
    fun aTickedLocationFindsDuplicatesAllTickedOffersUnselectAllAndAChangeOffersSave() {
        shown = loaded.tickAll(ticked = true).add(listOf("/sd/Birds"))
        showStep()
        composeRule.onNodeWithTag(Tags.START).assertTextEquals("Find duplicates")
        composeRule.onNodeWithTag(Tags.SELECT_ALL).assertTextEquals("Unselect all").performClick()
        composeRule.onNodeWithTag(Tags.SAVE).performClick()
        assertEquals(listOf("tick all false", "save"), events)
    }

    @Test
    fun withNothingPickedOrTickedThereIsNothingToCheckYet() {
        shown = loaded
        picked = emptyList()
        showStep()
        composeRule.onNodeWithText("Nothing was picked: tick the folders to check.").assertExists()
        composeRule.onNodeWithTag(Tags.START).assertTextEquals("Find duplicates").assertIsNotEnabled()
        shown = loaded.toggle("/sd/Cats")
        composeRule.onNodeWithTag(Tags.START).assertIsEnabled()
    }

    @Test
    fun aMissingFolderSaysWhyCannotBeTickedAndCanBeRemoved() {
        shown = loaded.withProblems(mapOf("/sd/Cats" to FolderProblem.NOT_FOUND))
        showStep()
        composeRule.onNodeWithTag(Tags.row("/sd/Cats")).assert(hasAnyDescendant(hasText("Folder not found")))
        composeRule.onNodeWithTag(Tags.row("/sd/Dogs")).assert(hasAnyDescendant(hasText("Folder not found")).not())
        composeRule.onNode(isToggleable() and hasText("Cats")).assertIsNotEnabled().assertIsOff()
        composeRule.onNode(isToggleable() and hasText("Dogs")).assertIsEnabled()
        composeRule.onNodeWithTag(Tags.remove("/sd/Cats")).performClick()
        assertEquals(listOf("remove /sd/Cats"), events)

        shown = loaded.withProblems(listOf("/sd/Cats", "/sd/Dogs").associateWith { FolderProblem.NO_STORAGE })
        composeRule.onNodeWithTag(Tags.row("/sd/Cats")).assert(hasAnyDescendant(hasText("Storage not connected")))
        composeRule.onNodeWithTag(Tags.SELECT_ALL).assertDoesNotExist() // nothing to select
    }

    @Test
    fun withoutLocationsTheStepSaysHowToAddThemAndOffersNoSelectAll() {
        shown = LocationStepState().withStored(emptyList())
        showStep()
        composeRule.onNodeWithText("None saved yet", substring = true).assertExists()
        composeRule.onNodeWithTag(Tags.SELECT_ALL).assertDoesNotExist()
        composeRule.onNodeWithTag(Tags.ADD).assertExists()
    }

    @Test
    @Config(qualifiers = "w320dp-h700dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measuring
    fun theListsBarKeepsItsTitleAndSelectAllWholeOnASmallPhoneWithLargeText() {
        shown = loaded
        showStep(fontScale = 1.5f)
        composeRule.onTextIn(Tags.SELECT_ALL, "Select all").assertTextFits()
        composeRule.onNodeWithText("Locations · 2").assertTextFits()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
        const val SETTLE_MILLIS = 300L
    }
}
