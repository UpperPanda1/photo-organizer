package org.rafee_m.photo

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.AndroidFileOperations
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.feature.organizer.OrganizerDependencies
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.PickSourcesRoute
import org.rafee_m.photo.feature.organizer.picker.PickedSources
import org.rafee_m.photo.feature.organizer.picker.PickerPurpose

/** The organizer's picker opened for Find Duplicates: its own title and button, and the sources handed back. */
@RunWith(AndroidJUnit4::class)
class PickSourcesRouteTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private object Library : MediaLibrary {
        override fun roots() = listOf(StorageRoot("/sd", "", removable = false))
        override suspend fun list(folder: String) = listOf(FolderEntry("/sd/DCIM", "DCIM", type = null))
        override suspend fun scan(setup: SessionSetup) = emptyList<SessionItem>()
    }

    private val scope = MainScope()
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val stores = openStores(context, inMemory = true)
    private val deps = OrganizerDependencies(
        store = stores.sessions,
        folders = stores.folders,
        library = Library,
        liveSessions = LiveSessions(stores.sessions, scope),
        files = AndroidFileOperations(context) {},
    )

    @After
    fun tearDown() = scope.cancel()

    private val picked = mutableListOf<PickedSources>()

    private fun show(purpose: PickerPurpose = PickerPurpose.FIND_DUPLICATES) {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                PickSourcesRoute(
                    deps = deps,
                    purpose = purpose,
                    hasAccess = true,
                    onRequestAccess = {},
                    onClose = {},
                    onPicked = { picked += it },
                )
            }
        }
    }

    @Test
    fun theTickedSourcesAreHandedBackWithoutAFolderStep() {
        show()
        composeRule.onNodeWithText("Choose what to check").assertExists()
        composeRule.onNodeWithText("Internal storage").performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.PICKER_CHECKBOX, useUnmergedTree = true).performClick()

        // The predefined search locations come next (Find Duplicates' own step), so the button says Next.
        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).assertTextEquals("Next").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(PickedSources("DCIM", listOf("/sd/DCIM"), MediaType.entries.toSet())), picked)
        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).assertExists() // still the picker: no folder step
    }

    @Test
    fun nothingNeedsTickingToGoOnToThePredefinedLocations() {
        show()
        composeRule.onNodeWithText("Tick folders or photos to check, or go on to your predefined locations.")
            .assertExists()

        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).assertIsEnabled().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(PickedSources("", emptyList(), MediaType.entries.toSet())), picked)
    }

    /** A rename needs something to rename, unlike a scan. */
    @Test
    fun aRenameNeedsSomethingTicked() {
        show(PickerPurpose.RENAME)
        composeRule.onNodeWithText("Choose what to rename").assertExists()
        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).assertIsNotEnabled()
        composeRule.onNodeWithText("Internal storage").performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.PICKER_CHECKBOX, useUnmergedTree = true).performClick()

        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("/sd/DCIM"), picked.single().sources)
    }
}
