package org.rafee_m.photo

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.feature.organizer.FolderPickerRoute
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.folders.FolderBrowser

/** The folder picker connected to its browser, as the folder step and the swipe screen show it. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class FolderPickerRouteTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private object Library : MediaLibrary {
        val tree = mapOf(
            "/sd" to listOf(folder("/sd/Cats"), folder("/sd/Dogs")),
            "/sd/Cats" to emptyList(),
        )

        override fun roots() = listOf(StorageRoot("/sd", "", removable = false))
        override suspend fun list(folder: String) = tree[folder].orEmpty()
        override suspend fun scan(setup: SessionSetup) = emptyList<SessionItem>()

        fun folder(path: String) = FolderEntry(path, path.substringAfterLast('/'), type = null)
    }

    private val browser = FolderBrowser(Library, CoroutineScope(UnconfinedTestDispatcher())).apply { start() }
    private var added: List<String>? = null
    private val closed get() = !browser.state.value.open

    private fun show() = composeRule.setContent {
        PhotoTheme(dynamicColor = false) {
            FolderPickerRoute(browser, onAdd = { added = it })
        }
    }

    private fun back() = composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun twoFoldersTickedTogetherAreAddedTogether() {
        show()
        composeRule.onNodeWithText("Internal storage").performClick()
        composeRule.onAllNodesWithTag(OrganizerTestTags.FOLDER_PICKER_CHECKBOX)[0].performClick()
        composeRule.onAllNodesWithTag(OrganizerTestTags.FOLDER_PICKER_CHECKBOX)[1].performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_PICKER_DONE).performClick()
        assertEquals(listOf("/sd/Cats", "/sd/Dogs"), added)
        assertEquals(true, closed)
    }

    @Test
    fun backGoesUpFolderByFolderAndClosesAtTheRoots() {
        show()
        composeRule.onNodeWithText("Internal storage").performClick()
        composeRule.onNodeWithText("Cats").performClick()
        back()
        composeRule.onNodeWithText("Dogs").assertExists()
        back()
        composeRule.onNodeWithText("Internal storage").assertExists()
        assertEquals(false, closed)
        back()
        composeRule.waitForIdle()
        assertEquals(true, closed)
        assertEquals(null, added)
    }
}
