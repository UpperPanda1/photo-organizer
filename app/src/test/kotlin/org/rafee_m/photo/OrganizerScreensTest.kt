package org.rafee_m.photo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionInfo
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.folders.RemoveFolderDialog
import org.rafee_m.photo.feature.organizer.picker.FolderStepActions
import org.rafee_m.photo.feature.organizer.picker.FolderStepState
import org.rafee_m.photo.feature.organizer.picker.FolderStepTestTags
import org.rafee_m.photo.feature.organizer.picker.NewSessionActions
import org.rafee_m.photo.feature.organizer.picker.NewSessionScreen
import org.rafee_m.photo.feature.organizer.picker.NewSessionState
import org.rafee_m.photo.feature.organizer.picker.PickerStep
import org.rafee_m.photo.feature.organizer.picker.StepFolder
import org.rafee_m.photo.feature.organizer.sessions.SessionsScreen
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The organizer's stateless screens: what they show and which callbacks they fire. */
@RunWith(AndroidJUnit4::class)
class OrganizerScreensTest {
    private companion object {
        const val DRAG_STEPS = 10
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()

    private fun showSessions(sessions: List<SessionInfo>?) = composeRule.setContent {
        PhotoTheme(dynamicColor = false) {
            SessionsScreen(
                sessions = sessions,
                onBack = { events += "back" },
                onNewSession = { events += "new" },
                onOpenSession = { events += "open $it" },
                onOpenSettings = { events += "settings" },
                onRename = { id, name -> events += "rename $id $name" },
                onDelete = { events += "delete $it" },
            )
        }
    }

    /** What the picker shows; tests can change it after [showPicker] (e.g. open another folder). */
    private var pickerState by mutableStateOf(NewSessionState())

    private fun showPicker(
        state: NewSessionState,
        hasAccess: Boolean = true,
        thumbnails: Boolean = false,
        fontScale: Float = 1f,
    ) = composeRule.setContent {
        pickerState = state
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            PhotoTheme(dynamicColor = false) {
                NewSessionScreen(
                    state = pickerState,
                    hasAccess = hasAccess,
                    showThumbnails = thumbnails,
                    actions = NewSessionActions(
                        onClose = { events += "close" },
                        onUp = { events += "up" },
                        onRequestAccess = { events += "access" },
                        onOpenRoot = { events += "root ${it.path}" },
                        onOpen = { events += "open ${it.path}" },
                        onOpenTrail = { events += "trail $it" },
                        onToggle = { events += "toggle ${it.path}" },
                        onToggleCurrentFolder = { events += "toggle folder" },
                        onMediaType = { type, on -> events += "type $type $on" },
                        onSort = { events += "sort $it" },
                        onNext = { events += "next" },
                        folders = FolderStepActions(
                            onToggle = { events += "toggle $it" },
                            onRemove = { events += "remove $it" },
                            onStar = { events += "star $it" },
                            onUnstar = { events += "unstar $it" },
                            onReorderUniversal = { events += "reorder universal $it" },
                            onReorderSelected = { events += "reorder selected $it" },
                            onSort = { events += "sort $it" },
                            onSaveUniversal = { events += "save" },
                            onAdd = { events += "add folder" },
                            onTickAll = { universal, ticked -> events += "tick all universal=$universal $ticked" },
                        ),
                        onStart = { events += "start" },
                    ),
                )
            }
        }
    }

    @Test
    fun emptySessionListInvitesToStartOne() {
        showSessions(emptyList())
        composeRule.onNodeWithText("No sessions yet").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.NEW_SESSION_BUTTON).performClick()
        assertEquals(listOf("new"), events)
    }

    @Test
    fun sessionCardShowsProgressOpensAndDeletesOnlyAfterConfirming() {
        showSessions(listOf(session(id = 4, total = 1596, undecided = 1568)))
        composeRule.onNodeWithText("Trip").assertIsDisplayed()
        composeRule.onNodeWithText("1568 left of 1596").assertIsDisplayed()
        composeRule.onNodeWithText("DCIM/Camera +1 more").assertIsDisplayed()

        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_CARD).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_MENU).performClick()
        composeRule.onNodeWithText("Delete session").performClick()
        assertEquals(listOf("open 4"), events)
        composeRule.onNodeWithText("Delete this session?").assertIsDisplayed()
        composeRule.onNodeWithText("Delete session").performClick()
        assertEquals(listOf("open 4", "delete 4"), events)
    }

    @Test
    fun finishedSessionSaysSo() {
        showSessions(listOf(session(id = 1, total = 3, undecided = 0)))
        composeRule.onNodeWithText("All sorted · 3 items").assertIsDisplayed()
    }

    @Test
    fun withoutAccessThePickerAsksForItFirst() {
        showPicker(NewSessionState(), hasAccess = false)
        composeRule.onNodeWithText("Allow access to your photos").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).assertDoesNotExist()
        composeRule.onNodeWithTag(OrganizerTestTags.GRANT_ACCESS_BUTTON).performClick()
        assertEquals(listOf("access"), events)
    }

    @Test
    fun folderRowsOpenOrTickAndStartNeedsASelection() {
        val folder = FolderEntry("/sd/DCIM", "DCIM", type = null)
        val photo = FolderEntry("/sd/a.jpg", "a.jpg", MediaType.PHOTO, 2_030_000)
        showPicker(NewSessionState(folder = "/sd", entries = listOf(folder, photo)))

        composeRule.onNodeWithText("2.0 MB").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).assertIsNotEnabled()
        composeRule.onNodeWithText("DCIM").performClick()
        composeRule.onAllNodesWithTag(OrganizerTestTags.PICKER_CHECKBOX)[1].performClick()
        assertEquals(listOf("open /sd/DCIM", "toggle /sd/a.jpg"), events)
    }

    @Test
    fun anotherFolderOpensAtItsTopNotAtTheScrollPositionOfTheLastOne() {
        fun photos(folder: String) = (1..60).map { FolderEntry("$folder/$it.jpg", "$folder $it", MediaType.PHOTO, 1) }
        showPicker(NewSessionState(folder = "/sd/A", entries = photos("/sd/A")))
        composeRule.onNodeWithTag(OrganizerTestTags.PICKER_LIST).performScrollToIndex(59)

        pickerState = pickerState.copy(folder = "/sd/B", entries = photos("/sd/B"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("/sd/B 1").assertIsDisplayed()
    }

    @Test
    fun theListOrderIsAboveAnOpenFoldersListOnlyAndShowsTheCurrentChoice() {
        showPicker(NewSessionState())
        composeRule.onNodeWithTag(OrganizerTestTags.SORT_BUTTON).assertDoesNotExist() // the list of storage roots

        val photo = FolderEntry("/sd/a.jpg", "a.jpg", MediaType.PHOTO)
        pickerState = NewSessionState(folder = "/sd", entries = listOf(photo))
        composeRule.onNodeWithTag(OrganizerTestTags.SORT_BUTTON).assertContentDescriptionEquals("Sort the list")
            .performClick()
        composeRule.onNodeWithText("Name A–Z").assertIsDisplayed() // the current choice, with a tick
        composeRule.onNodeWithText("Largest first").performClick()

        assertEquals(listOf("sort LARGEST"), events)
        // Six list orders; the session's own orders (date taken, random) are not offered here.
        composeRule.onNodeWithText("Random").assertDoesNotExist()
    }

    @Test
    fun photosAndVideosShowThumbnailsOnlyWhenTheSettingIsOnAndFoldersNever() {
        val entries = listOf(
            FolderEntry("/sd/DCIM", "DCIM", type = null),
            FolderEntry("/sd/a.jpg", "a.jpg", MediaType.PHOTO),
            FolderEntry("/sd/b.mp4", "b.mp4", MediaType.VIDEO),
        )
        showPicker(NewSessionState(folder = "/sd", entries = entries), thumbnails = true)
        composeRule.onAllNodesWithTag(OrganizerTestTags.PICKER_THUMBNAIL, useUnmergedTree = true).assertCountEquals(2)

        pickerState = pickerState.copy(folder = "/sd/other") // a fresh list
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag(OrganizerTestTags.PICKER_THUMBNAIL, useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun withoutTheSettingRowsShowOnlyTheirIcon() {
        val photo = FolderEntry("/sd/a.jpg", "a.jpg", MediaType.PHOTO)
        showPicker(NewSessionState(folder = "/sd", entries = listOf(photo)))
        composeRule.onAllNodesWithTag(OrganizerTestTags.PICKER_THUMBNAIL, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun selectedItemsAreListedAndNextIsOffered() {
        val folder = FolderEntry("/sd/DCIM", "DCIM", type = null)
        showPicker(NewSessionState(folder = "/sd", entries = listOf(folder), selected = listOf(folder)))
        composeRule.onNodeWithText("1 selected").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).assertIsEnabled().assertTextEquals("Next")
            .performClick()
        assertEquals(listOf("next"), events)
    }

    private val cats = TargetFolder(1, "/sd/Cats", "Cats", 0)

    /** Universal Trips (stored), selected Cats and Dogs; [ticked] paths ticked. */
    private fun folderStep(vararg ticked: String, stored: List<String> = listOf("/sd/Trips")) = NewSessionState(
        step = PickerStep.FOLDERS,
        folderStep = FolderStepState(
            universal = listOf(StepFolder("/sd/Trips", ticked = "/sd/Trips" in ticked)),
            selected = listOf("/sd/Cats", "/sd/Dogs").map { StepFolder(it, ticked = it in ticked) },
            storedUniversal = stored,
        ),
    )

    @Test
    fun withNothingTickedTheFolderStepSaysSkipAndEachRowReportsItsActions() {
        showPicker(folderStep())
        // Skip no longer includes the universal folders, so the note saying it did is gone.
        composeRule.onNodeWithText("Universal folders are included if “Skip” is selected").assertDoesNotExist()
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_STEP_SAVE).assertDoesNotExist()
        composeRule.onNodeWithTag(OrganizerTestTags.START_BUTTON).assertTextEquals("Skip").performClick()
        // The checkbox is part of the row's one toggle (one node for TalkBack).
        composeRule.onNodeWithTag(FolderStepTestTags.stepCheck("/sd/Trips"), useUnmergedTree = true).performScrollTo()
            .performClick()
        composeRule.onNodeWithTag(FolderStepTestTags.stepStar("/sd/Trips")).performScrollTo().performClick()
        composeRule.onNodeWithTag(FolderStepTestTags.stepStar("/sd/Cats")).performScrollTo().performClick()
        composeRule.onNodeWithTag(FolderStepTestTags.stepRemove("/sd/Dogs")).performScrollTo().performClick()
        composeRule.onNodeWithText("Cats", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.PICKER_ADD_FOLDER).performScrollTo().performClick()
        assertEquals(
            listOf(
                "start",
                "toggle /sd/Trips",
                "unstar /sd/Trips",
                "star /sd/Cats",
                "remove /sd/Dogs",
                "toggle /sd/Cats",
                "add folder",
            ),
            events,
        )
    }

    @Test
    fun eachListsBarSelectsOrUnselectsAllOfItsOwnFolders() {
        showPicker(folderStep("/sd/Trips")) // every universal folder ticked, no selected one
        composeRule.onNodeWithTag(FolderStepTestTags.selectAll(universal = true))
            .assertTextEquals("Unselect all")
            .performClick()
        composeRule.onNodeWithTag(FolderStepTestTags.selectAll(universal = false))
            .assertTextEquals("Select all")
            .performClick()
        assertEquals(listOf("tick all universal=true false", "tick all universal=false true"), events)
    }

    @Test
    @Config(qualifiers = "w320dp-h700dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measuring
    fun bothBarsKeepSelectAllWholeOnASmallPhoneWithLargeText() {
        showPicker(folderStep(), fontScale = 1.5f)
        // Beside a long title it goes on a line of its own, so neither is cut; beside the sort menu, the menu's
        // label gives way.
        composeRule.onTextIn(OrganizerTestTags.FOLDER_STEP_UNIVERSAL, "Universal folders · 1").assertTextFits()
        composeRule.onTextIn(FolderStepTestTags.selectAll(universal = true), "Select all").assertTextFits()
        composeRule.onTextIn(FolderStepTestTags.selectAll(universal = false), "Select all").assertTextFits()
    }

    @Test
    fun withAFolderTickedItSaysStartAndUnsavedUniversalChangesOfferSave() {
        showPicker(folderStep("/sd/Cats", stored = listOf("/sd/Trips", "/sd/Family")))
        composeRule.onNodeWithTag(OrganizerTestTags.START_BUTTON).assertTextEquals("Start")
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_STEP_SAVE).performClick()
        assertEquals(listOf("save"), events)
    }

    @Test
    fun eachSectionCollapsesOnItsOwn() {
        showPicker(folderStep())
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_STEP_UNIVERSAL).performClick()
        composeRule.onNodeWithTag(FolderStepTestTags.stepFolder("/sd/Trips")).assertDoesNotExist()
        composeRule.onNodeWithTag(FolderStepTestTags.stepFolder("/sd/Cats")).assertIsDisplayed()
        // By its title: the bar's middle holds its buttons (sort, Select all).
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_STEP_SELECTED).performTouchInput {
            click(percentOffset(0.1f, 0.5f))
        }
        composeRule.onNodeWithTag(FolderStepTestTags.stepFolder("/sd/Cats")).assertDoesNotExist()
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_STEP_UNIVERSAL).performClick()
        composeRule.onNodeWithTag(FolderStepTestTags.stepFolder("/sd/Trips")).assertIsDisplayed()
    }

    @Test
    fun theSelectedFoldersCanBeSorted() {
        showPicker(folderStep())
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_STEP_SORT).assertTextEquals("Order picked").performClick()
        composeRule.onNodeWithText("Name Z–A").performClick()
        assertEquals(listOf("sort NAME_DESC"), events)
    }

    @Test
    fun draggingAHandlePastTheNextRowReportsTheNewOrderWhenLifted() {
        showPicker(folderStep())
        composeRule.onNodeWithTag(OrganizerTestTags.PICKER_ADD_FOLDER).performScrollTo()
        val handle = composeRule.onNodeWithTag(FolderStepTestTags.stepHandle("/sd/Cats"))
        val rowHeight = composeRule.onNodeWithTag(FolderStepTestTags.stepFolder("/sd/Cats")).fetchSemanticsNode()
            .size.height.toFloat()
        handle.performTouchInput { down(center) }
        // Frames between moves, as on a phone: the rows recompose in their new order while the finger is down.
        repeat(DRAG_STEPS) {
            handle.performTouchInput { moveBy(Offset(0f, rowHeight * 1.5f / DRAG_STEPS)) }
            composeRule.waitForIdle()
        }
        assertEquals(emptyList<String>(), events)
        handle.performTouchInput { up() }
        assertEquals(listOf("reorder selected [/sd/Dogs, /sd/Cats]"), events)
    }

    @Test
    fun forTalkBackEachRowIsOneToggleAndTheHandleOffersNoTap() {
        showPicker(folderStep("/sd/Cats"))
        composeRule.onNode(hasText("Cats") and isToggleable()).assertIsOn()
        composeRule.onNode(hasText("Dogs") and isToggleable()).assertIsOff()
        composeRule.onNodeWithTag(FolderStepTestTags.stepHandle("/sd/Cats"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
            .assertContentDescriptionEquals("Drag to reorder Cats")
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun withTalkBackAFolderMovesByAnAction() {
        showPicker(folderStep())
        composeRule.onNodeWithTag(FolderStepTestTags.stepHandle("/sd/Dogs"))
            .performCustomAccessibilityActionWithLabel("Move Dogs up")
        assertEquals(listOf("reorder selected [/sd/Dogs, /sd/Cats]"), events)
    }

    @Test
    fun removingAFolderWithPendingMovesSaysHowManyAndAsks() {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                RemoveFolderDialog(cats, pendingMoves = 12, onConfirm = { events += "remove" }, onDismiss = {})
            }
        }
        composeRule.onNodeWithText("Remove Cats?").assertIsDisplayed()
        composeRule.onNodeWithText("Photos set to move into it: 12.", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.CONFIRM_REMOVE_FOLDER).performClick()
        assertEquals(listOf("remove"), events)
    }

    @Test
    fun theFolderStepGoesBackToTheSources() {
        showPicker(folderStep())
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertEquals(listOf("up"), events)
    }

    private fun session(id: Long, total: Int, undecided: Int) = SessionInfo(
        id = id,
        setup = SessionSetup("Trip", listOf("/sd/DCIM/Camera", "/sd/Pictures")),
        cursor = 0,
        createdAt = 0,
        updatedAt = 0,
        total = total,
        undecided = undecided,
    )
}
