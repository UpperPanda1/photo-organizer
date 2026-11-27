package org.rafee_m.photo

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.request.allowHardware
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.swipe.FullScreenViewer
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The full-screen viewer: double tap and pinch zoom the photo (graphics layer), close and Back leave it. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real image decoding for the loaded-photo test
class FullScreenViewerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val temp = TemporaryFolder()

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

    /**
     * With a real landscape photo loaded, its fitted height (not the screen's) limits panning: zoomed 2.5× on a tall
     * phone it is still shorter than the screen, so it cannot be moved up or down at all.
     */
    @OptIn(DelicateCoilApi::class)
    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun aLoadedPhotosOwnShapeLimitsPanning() {
        SingletonImageLoader.reset()
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(composeRule.activity)
                .coroutineContext(Dispatchers.Unconfined)
                .allowHardware(false)
                .memoryCache(null)
                .build(),
        )
        val file = temp.newFile("wide.jpg").apply {
            val bitmap = Bitmap.createBitmap(1200, 600, Bitmap.Config.ARGB_8888)
            outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        }
        val wide = photo.copy(path = file.path, name = "wide.jpg")
        var loaded = false
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                // The same request the viewer makes succeeds here, so the photo really is decodable in this test.
                coil3.compose.AsyncImage(file, null, onSuccess = { loaded = true }, modifier = Modifier.size(1.dp))
                FullScreenViewer(wide, onClose = {})
            }
        }
        composeRule.waitUntil(TIMEOUT_MILLIS) { loaded }
        fun bounds() = composeRule.onNodeWithContentDescription("wide.jpg").fetchSemanticsNode().boundsInRoot
        val fitCentre = bounds().center
        val viewer = composeRule.onNodeWithTag(OrganizerTestTags.FULL_SCREEN_VIEWER)

        viewer.performTouchInput { doubleClick(center) }
        composeRule.waitForIdle()
        viewer.performTouchInput { swipe(center, center + Offset(0f, height / 3f)) }
        composeRule.waitForIdle()

        assertEquals(fitCentre.y, bounds().center.y, 1f)
        SingletonImageLoader.reset()
    }

    @Test
    fun closeAndBackLeaveTheViewer() {
        show()
        composeRule.onNodeWithTag(OrganizerTestTags.FULL_SCREEN_CLOSE).performClick()
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertEquals(2, closed)
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
