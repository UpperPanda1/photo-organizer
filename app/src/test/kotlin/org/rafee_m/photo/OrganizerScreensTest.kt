package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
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
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.picker.NewSessionActions
import org.rafee_m.photo.feature.organizer.picker.NewSessionScreen
import org.rafee_m.photo.feature.organizer.picker.NewSessionState
import org.rafee_m.photo.feature.organizer.sessions.SessionsScreen

/** The organizer's stateless screens: what they show and which callbacks they fire. */
@RunWith(AndroidJUnit4::class)
class OrganizerScreensTest {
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
                onRename = { id, name -> events += "rename $id $name" },
                onDelete = { events += "delete $it" },
            )
        }
    }

    /** What the picker shows; tests can change it after [showPicker] (e.g. open another folder). */
    private var pickerState by mutableStateOf(NewSessionState())

    private fun showPicker(state: NewSessionState, hasAccess: Boolean = true) = composeRule.setContent {
        pickerState = state
        PhotoTheme(dynamicColor = false) {
            NewSessionScreen(
                state = pickerState,
                hasAccess = hasAccess,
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
                    onStart = { events += "start" },
                ),
            )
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
        composeRule.onNodeWithTag(OrganizerTestTags.START_BUTTON).assertDoesNotExist()
        composeRule.onNodeWithTag(OrganizerTestTags.GRANT_ACCESS_BUTTON).performClick()
        assertEquals(listOf("access"), events)
    }

    @Test
    fun folderRowsOpenOrTickAndStartNeedsASelection() {
        val folder = FolderEntry("/sd/DCIM", "DCIM", type = null)
        val photo = FolderEntry("/sd/a.jpg", "a.jpg", MediaType.PHOTO, 2_030_000)
        showPicker(NewSessionState(folder = "/sd", entries = listOf(folder, photo)))

        composeRule.onNodeWithText("2.0 MB").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.START_BUTTON).assertIsNotEnabled()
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
    fun selectedItemsAreListedAndStartIsOffered() {
        val folder = FolderEntry("/sd/DCIM", "DCIM", type = null)
        showPicker(NewSessionState(folder = "/sd", entries = listOf(folder), selected = listOf(folder)))
        composeRule.onNodeWithText("1 selected").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.START_BUTTON).assertIsEnabled().performClick()
        assertEquals(listOf("start"), events)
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
