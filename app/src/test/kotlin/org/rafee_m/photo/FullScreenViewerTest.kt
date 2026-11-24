package org.rafee_m.photo

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.swipe.FullScreenViewer

/** The full-screen viewer: double tap and pinch zoom the photo (graphics layer), close and Back leave it. */
@RunWith(AndroidJUnit4::class)
class FullScreenViewerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var closed = 0
    private val photo = SessionItem(1, "/sd/a.jpg", "a.jpg", 1, 0, 0, MediaType.PHOTO)

    private fun show() = composeRule.setContent {
        PhotoTheme(dynamicColor = false) { FullScreenViewer(photo, onClose = { closed++ }) }
    }

    /** The photo's bounds as drawn: its node is inside the zoom's graphics layer. */
    private fun photoBounds(): Rect =
        composeRule.onNodeWithContentDescription("a.jpg").fetchSemanticsNode().boundsInRoot

    @Test
    fun doubleTapZoomsInAndADoubleTapAgainZoomsOut() {
        show()
        val fit = photoBounds()

        composeRule.onNodeWithTag(OrganizerTestTags.FULL_SCREEN_VIEWER).performTouchInput { doubleClick(center) }
        composeRule.waitForIdle()
        assertEquals(fit.width * 2.5f, photoBounds().width, 2f)

        composeRule.onNodeWithTag(OrganizerTestTags.FULL_SCREEN_VIEWER).performTouchInput { doubleClick(center) }
        composeRule.waitForIdle()
        assertEquals(fit, photoBounds())
    }

    @Test
    fun pinchingOutZoomsIn() {
        show()
        val fit = photoBounds()
        composeRule.onNodeWithTag(OrganizerTestTags.FULL_SCREEN_VIEWER).performTouchInput {
            pinch(
                start0 = center - Offset(20f, 0f),
                end0 = centerLeft,
                start1 = center + Offset(20f, 0f),
                end1 = centerRight,
            )
        }
        composeRule.waitForIdle()
        assertTrue("not zoomed: ${photoBounds().width} vs ${fit.width}", photoBounds().width > fit.width * 1.5f)
    }

    /** A finger resting on the zoomed photo requests no frames (waitForIdle would never return otherwise). */
    @Test
    fun holdingAFingerOnThePhotoLetsTheScreenRest() {
        show()
        composeRule.onNodeWithTag(OrganizerTestTags.FULL_SCREEN_VIEWER).performTouchInput {
            down(center)
            moveBy(Offset(30f, 0f))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(OrganizerTestTags.FULL_SCREEN_VIEWER).performTouchInput { up() }
    }

    @Test
    fun closeAndBackLeaveTheViewer() {
        show()
        composeRule.onNodeWithTag(OrganizerTestTags.FULL_SCREEN_CLOSE).performClick()
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertEquals(2, closed)
    }
}
