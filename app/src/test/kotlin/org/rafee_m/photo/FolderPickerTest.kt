package org.rafee_m.photo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.folders.FolderBrowser
import org.rafee_m.photo.feature.organizer.folders.FolderBrowserState
import org.rafee_m.photo.feature.organizer.folders.FolderPicker
import org.rafee_m.photo.feature.organizer.folders.FolderPickerActions
import org.rafee_m.photo.feature.organizer.folders.FolderPickerMode

/** The full-screen folder picker: browsing, ticking several folders at once, naming a new one. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class FolderPickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private object Library : MediaLibrary {
        val tree = mapOf(
            "/sd" to listOf(folder("/sd/Pictures"), photo("/sd/a.jpg")),
            "/sd/Pictures" to listOf(
                folder("/sd/Pictures/Cats"),
                folder("/sd/Pictures/Dogs"),
                photo("/sd/Pictures/b.jpg"),
            ),
        )

        override fun roots() = listOf(StorageRoot("/sd", "", removable = false))
        override suspend fun list(folder: String) = tree[folder].orEmpty()
        override suspend fun scan(setup: SessionSetup) = emptyList<SessionItem>()

        fun folder(path: String) = FolderEntry(path, path.substringAfterLast('/'), type = null)
        fun photo(path: String) = FolderEntry(path, path.substringAfterLast('/'), MediaType.PHOTO, 1)
    }

    private val browser = FolderBrowser(Library, CoroutineScope(UnconfinedTestDispatcher()))

    @Test
    fun severalFoldersCanBeTickedAcrossFoldersAndOnlyFoldersAreListed() {
        browser.start()
        browser.open("/sd")
        assertEquals(listOf("/sd/Pictures"), browser.state.value.subfolders)
        browser.toggle("/sd/Pictures")
        browser.open("/sd/Pictures")
        browser.toggle("/sd/Pictures/Cats")
        browser.toggle("/sd/Pictures/Dogs")
        browser.toggle("/sd/Pictures/Dogs")
        // A folder and one inside it are separate targets: both stay ticked.
        assertEquals(listOf("/sd/Pictures", "/sd/Pictures/Cats"), browser.state.value.selected)
        assertEquals(listOf("Pictures"), browser.state.value.trail)
    }

    @Test
    fun aNewFolderIsTickedByItsPathAndStartingAgainClearsTheChoice() {
        browser.start()
        browser.open("/sd/Pictures")
        browser.create(" Birds ")
        assertEquals(listOf("/sd/Pictures/Birds"), browser.state.value.selected)
        browser.start()
        assertEquals(FolderBrowserState(roots = Library.roots(), open = true), browser.state.value)
    }

    @Test
    fun thePickerIsOpenFromStartUntilClosed() {
        assertFalse("closed until started", browser.state.value.open)
        browser.start()
        assertTrue(browser.state.value.open)
        browser.close()
        assertFalse(browser.state.value.open)
    }

    @Test
    fun upGoesBackToTheRootsAndThenReportsThatThePickerShouldClose() {
        browser.start()
        browser.open("/sd")
        browser.open("/sd/Pictures")
        assertTrue(browser.up())
        assertEquals("/sd", browser.state.value.folder)
        assertTrue(browser.up())
        assertEquals(null, browser.state.value.folder)
        assertFalse(browser.up())
    }

    private val events = mutableListOf<String>()

    private fun show(state: FolderBrowserState, mode: FolderPickerMode = FolderPickerMode.TARGETS) {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                FolderPicker(
                    state = state,
                    actions = FolderPickerActions(
                        onClose = { events += "close" },
                        onUp = { events += "up" },
                        onOpen = { events += "open $it" },
                        onOpenTrail = { events += "trail $it" },
                        onToggle = { events += "toggle $it" },
                        onCreate = { events += "create $it" },
                        onDone = { events += "done" },
                    ),
                    mode = mode,
                )
            }
        }
    }

    private val inPictures = FolderBrowserState(
        roots = Library.roots(),
        folder = "/sd/Pictures",
        subfolders = listOf("/sd/Pictures/Cats", "/sd/Pictures/Dogs"),
    )

    @Test
    fun choosingPlacesToLookInOffersNoNewFolder() {
        show(inPictures, FolderPickerMode.LOCATIONS)
        composeRule.onNodeWithText("Cats").assertExists()
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_PICKER_NEW).assertDoesNotExist()
        composeRule.onNodeWithText("Tick the folders to look in. You can tick several, in any folder.").assertExists()
    }

    @Test
    fun rowsOpenOrTickAndAddNeedsAChoice() {
        show(inPictures)
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_PICKER_DONE).assertIsNotEnabled()
        composeRule.onNodeWithText("Cats").performClick()
        composeRule.onAllNodesWithTag(OrganizerTestTags.FOLDER_PICKER_CHECKBOX)[1].performClick()
        composeRule.onNodeWithText("Select this folder").performClick()
        assertEquals(
            listOf("open /sd/Pictures/Cats", "toggle /sd/Pictures/Dogs", "toggle /sd/Pictures"),
            events,
        )
    }

    @Test
    fun theChosenFoldersAreListedAndAddReportsThem() {
        show(inPictures.copy(selected = listOf("/sd/Pictures/Cats", "/sd/Other/Trips")))
        composeRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeRule.onNodeWithText("Trips").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_PICKER_DONE).assertIsEnabled().performClick()
        assertEquals(listOf("done"), events)
    }

    @Test
    fun aNewFolderIsNamedInsideTheOpenFolder() {
        show(inPictures)
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_PICKER_NEW).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_PICKER_NEW_NAME).performTextInput("Birds")
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_PICKER_CREATE).performClick()
        assertEquals(listOf("create Birds"), events)
    }

    @Test
    fun atTheRootsThePickerClosesAndOffersNoNewFolder() {
        show(FolderBrowserState(roots = Library.roots()))
        composeRule.onNodeWithText("Internal storage").performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_PICKER_NEW).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Close").performClick()
        assertEquals(listOf("open /sd", "close"), events)
    }
}
