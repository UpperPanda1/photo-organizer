package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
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
import org.rafee_m.photo.feature.organizer.swipe.rememberDeckState

/**
 * Frame-by-frame look at the fly-off and hand-over between two cards: the photo waiting underneath must stay on
 * screen in every frame while it becomes the top card (a single frame drawn elsewhere shows as a blink after each
 * swipe). The Compose test rule runs effects before the next layout, so it cannot see the frame a phone draws
 * between the hand-over and the deck's reset effect; `SwipeHandOverTest` checks that one.
 */
@RunWith(AndroidJUnit4::class)
class SwipeFrameTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun item(id: Long) = SessionItem(id, "/sd/$id.jpg", "$id.jpg", 1_000, 0, 0, MediaType.PHOTO)

    private fun state(current: Long) = SwipeState(
        name = "Camera",
        current = item(current),
        upcoming = listOf(item(current + 1)),
        total = 10,
        undecided = 10 - current.toInt(),
        kept = 0,
        deleted = 0,
        moved = 0,
        canUndo = false,
    )

    @Test
    fun nextPhotoStaysOnScreenInEveryFrameWhileItBecomesTheTopCard() {
        composeRule.setContent {
            // Stands in for the view model: a decision makes the card underneath the current one.
            var current by remember { mutableStateOf(1L) }
            PhotoTheme(dynamicColor = false) {
                SwipeScreen(
                    screen = SwipeScreenState.Ready(state(current)),
                    config = SwiperConfig(),
                    deck = rememberDeckState(),
                    onOutcome = { if (it == SwipeOutcome.KEEP) current++ },
                    onClose = {},
                    onOpenReview = {},
                )
            }
        }
        composeRule.waitForIdle()
        // Bounds are clipped to the screen, so a card drawn (partly) off screen shows up as narrower.
        val cardWidth = photo("1.jpg").fetchSemanticsNodes().single().boundsInRoot.width
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag(OrganizerTestTags.KEEP_BUTTON).performClick()

        repeat(FRAMES) { frame ->
            composeRule.mainClock.advanceTimeByFrame()
            val width = photo("2.jpg").fetchSemanticsNodes().single().boundsInRoot.width
            // Underneath it is drawn at 94 %; anything clearly less means part of it left the screen.
            assertTrue(
                "frame $frame: next photo only $width of $cardWidth px on screen",
                width >= cardWidth * MIN_VISIBLE,
            )
        }
        // The hand-over really happened: the next photo is now the top card, and the one after it waits below.
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertTrue(photo("3.jpg").fetchSemanticsNodes().isNotEmpty())
    }

    private fun photo(name: String): SemanticsNodeInteractionCollection =
        composeRule.onAllNodes(hasContentDescription(name), useUnmergedTree = true)

    private companion object {
        /** Fly-off (180 ms) plus the hand-over, with room to spare. */
        const val FRAMES = 30
        const val MIN_VISIBLE = 0.9f
    }
}
