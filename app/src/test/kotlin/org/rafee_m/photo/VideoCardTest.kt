package org.rafee_m.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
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
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.swipe.SwipeOutcome
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreen
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreenState
import org.rafee_m.photo.feature.organizer.swipe.SwipeState
import org.rafee_m.photo.feature.organizer.swipe.VideoEngine
import org.rafee_m.photo.feature.organizer.swipe.VideoState
import org.rafee_m.photo.feature.organizer.swipe.rememberDeckState

/** Video cards on the swipe screen, with a fake player: what starts it, what stops it. */
@RunWith(AndroidJUnit4::class)
class VideoCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val outcomes = mutableListOf<SwipeOutcome>()

    private inner class FakeEngine : VideoEngine {
        private var listener: VideoEngine.Listener? = null

        override fun load(path: String, startMs: Long, listener: VideoEngine.Listener) {
            this.listener = listener
            calls += "load $path"
            listener.onReady(60_000)
            listener.onPlayingChanged(true)
        }

        override fun play() {
            calls += "play"
            listener?.onPlayingChanged(true)
        }

        override fun pause() {
            calls += "pause"
            listener?.onPlayingChanged(false)
        }

        override fun seekTo(ms: Long, exact: Boolean) = Unit

        override fun setMuted(muted: Boolean) = Unit

        override fun setScrubbing(on: Boolean) = Unit

        override fun positionMs() = 0L

        override fun stop() {
            calls += "stop"
        }

        override fun release() = Unit

        @Composable
        override fun Output(modifier: Modifier, keepScreenOn: Boolean) = Unit
    }

    private fun item(id: Long, type: MediaType) =
        SessionItem(id, "/sd/$id.mov", "$id.mov", 2_030_000, 0, 0, type)

    private fun show(current: SessionItem) = composeRule.setContent {
        PhotoTheme(dynamicColor = false) {
            val video = remember { VideoState { FakeEngine() } }
            SwipeScreen(
                screen = SwipeScreenState.Ready(
                    SwipeState(
                        name = "Camera",
                        current = current,
                        upcoming = emptyList(),
                        total = 1,
                        undecided = 1,
                        kept = 0,
                        deleted = 0,
                        moved = 0,
                        canUndo = false,
                    ),
                ),
                config = SwiperConfig(),
                deck = rememberDeckState(),
                onOutcome = { outcomes += it },
                onClose = {},
                onOpenReview = {},
                video = video,
            )
        }
    }

    @Test
    fun photosHaveNoPlayButtonAndNothingLoadsUntilPlayIsTapped() {
        show(item(1, MediaType.PHOTO))
        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_PLAY).assertDoesNotExist()
        assertTrue(calls.isEmpty())
    }

    @Test
    fun tappingPlayLoadsTheVideoAndShowsItsControls() {
        show(item(1, MediaType.VIDEO))
        assertTrue(calls.isEmpty())
        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_PLAY).performClick()
        assertEquals(listOf("load /sd/1.mov"), calls)
        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_SEEK).assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_FULL_SCREEN_BUTTON).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_FULL_SCREEN).assertIsDisplayed()
    }

    /** Owner's choice (2026-11-26): a card let go without a decision stays paused until play is tapped. */
    @Test
    fun aCardLetGoWithoutADecisionStaysPausedAndPlayResumesWithoutReloading() {
        show(item(1, MediaType.VIDEO))
        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_PLAY).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).performTouchInput {
            down(center)
            moveBy(Offset(60f, 0f))
            up()
        }
        composeRule.waitForIdle()
        assertTrue(outcomes.isEmpty())
        assertEquals(listOf("load /sd/1.mov", "pause"), calls)
        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_PLAY).performClick()
        assertEquals(listOf("load /sd/1.mov", "pause", "play"), calls)
        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_PLAY).assertDoesNotExist() // playing: no centre button
    }

    @Test
    fun swipingAPlayingVideoPausesItAndStillDecides() {
        show(item(1, MediaType.VIDEO))
        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_PLAY).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertEquals(listOf(SwipeOutcome.KEEP), outcomes)
        assertEquals("pause", calls.last())
    }
}
