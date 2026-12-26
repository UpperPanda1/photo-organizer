package org.rafee_m.photo

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.junit.After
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
import org.rafee_m.photo.feature.organizer.NewSessionRoute
import org.rafee_m.photo.feature.organizer.OrganizerDependencies
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SwiperConfig

/** The new-session picker as navigation shows it: the stored options reach the screen. */
@RunWith(AndroidJUnit4::class)
class NewSessionRouteTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private object Library : MediaLibrary {
        override fun roots() = listOf(StorageRoot("/sd", "", removable = false))
        override suspend fun list(folder: String) = listOf(FolderEntry("/sd/a.jpg", "a.jpg", MediaType.PHOTO, 1))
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

    private fun open(config: SwiperConfig) {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                NewSessionRoute(deps, hasAccess = true, onRequestAccess = {}, onClose = {}, onCreated = {}, config)
            }
        }
        composeRule.onNodeWithText("Internal storage").performClick()
        composeRule.onNodeWithText("a.jpg").assertExists()
    }

    @Test
    fun thumbnailsShowWhenTheSettingIsOn() {
        open(SwiperConfig(pickerThumbnails = true))
        composeRule.onAllNodesWithTag(OrganizerTestTags.PICKER_THUMBNAIL, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun noThumbnailsByDefault() {
        open(SwiperConfig())
        composeRule.onAllNodesWithTag(OrganizerTestTags.PICKER_THUMBNAIL, useUnmergedTree = true).assertCountEquals(0)
    }
}
