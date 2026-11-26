package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.IntSize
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
import org.rafee_m.photo.feature.organizer.swipe.rememberDeckState
import org.robolectric.annotation.Config

/**
 * How far a card must be dragged (Settings → Swipe distance, up/down like sideways), with slow drags so that only the
 * distance decides, never the flick speed.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp") // a common phone's size: the card is clearly taller than wide
class SwipeDistanceTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val outcomes = mutableListOf<SwipeOutcome>()
    private var config by mutableStateOf(SwiperConfig(trayVisible = false, stripVisible = false))

    /** The photo on top; each decision brings the next one (the deck flies a card off only towards a new one). */
    private var top by mutableStateOf(1L)

    private fun item(id: Long) = SessionItem(id, "/sd/$id.jpg", "$id.jpg", 1, 0, 0, MediaType.PHOTO)

    private fun show() = composeRule.setContent {
        PhotoTheme(dynamicColor = false) {
            SwipeScreen(
                screen = SwipeScreenState.Ready(
                    SwipeState(
                        name = "Camera",
                        current = item(top),
                        upcoming = listOf(item(top + 1)),
                        total = 2,
                        undecided = 2,
                        kept = 0,
                        deleted = 0,
                        moved = 0,
                        canUndo = true,
                    ),
                ),
                config = config,
                deck = rememberDeckState(),
                onOutcome = {
                    outcomes += it
                    top++
                },
                onClose = {},
                onOpenReview = {},
            )
        }
    }

    private fun cardSize(): IntSize =
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).fetchSemanticsNode().size

    /**
     * Drags the card by ([dx], [dy]) pixels over two seconds (far too slow to count as a flick) and returns what that
     * decided. The finger moves the touch slop further, since the card trails it by that much.
     */
    private fun slowDrag(dx: Float, dy: Float): SwipeOutcome {
        fun withSlop(v: Float) = if (v == 0f) 0f else v + Math.signum(v) * SLOP_ALLOWANCE_PX
        outcomes.clear()
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).performTouchInput { drag(withSlop(dx), withSlop(dy)) }
        composeRule.waitForIdle()
        return outcomes.singleOrNull() ?: SwipeOutcome.NONE
    }

    private fun TouchInjectionScope.drag(dx: Float, dy: Float) {
        down(center)
        repeat(STEPS) { moveBy(Offset(dx / STEPS, dy / STEPS), delayMillis = STEP_MILLIS) }
        up()
    }

    @Test
    fun sidewaysTheSwipeCountsAtTheSetShareOfTheCardsWidth() {
        show()
        val width = cardSize().width
        assertEquals(SwipeOutcome.NONE, slowDrag(0.25f * width, 0f))
        assertEquals(SwipeOutcome.KEEP, slowDrag(0.35f * width, 0f))
        config = config.copy(swipeThreshold = 0.5f)
        composeRule.waitForIdle()
        assertEquals(SwipeOutcome.NONE, slowDrag(0.45f * width, 0f))
        assertEquals(SwipeOutcome.DELETE, slowDrag(-0.55f * width, 0f))
    }

    @Test
    fun upAndDownUseTheCardsHeightUnlessSetToTheSameDistanceAsSideways() {
        show()
        val (width, height) = cardSize()
        assertTrue("the card is taller than wide", height > width * 1.3f)
        // 35 % of the width up: short of 30 % of the height, so it springs back.
        assertEquals(SwipeOutcome.NONE, slowDrag(0f, -0.35f * width))
        assertEquals(SwipeOutcome.SKIP, slowDrag(0f, -0.35f * height))
        config = config.copy(sameDistanceUpDown = true)
        composeRule.waitForIdle()
        assertEquals(SwipeOutcome.SKIP, slowDrag(0f, -0.35f * width))
        assertEquals(SwipeOutcome.UNDO, slowDrag(0f, 0.35f * width))
        assertEquals(SwipeOutcome.NONE, slowDrag(0f, -0.25f * width))
    }

    /** A short drag (60 px, far below the swipe distance) at about 600 px per second; the screen is mdpi (px = dp). */
    private fun quickShortFlick(): SwipeOutcome {
        outcomes.clear()
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).performTouchInput {
            down(center)
            repeat(FLICK_STEPS) { moveBy(Offset(-FLICK_STEP_PX, 0f), delayMillis = FLICK_STEP_MILLIS) }
            up()
        }
        composeRule.waitForIdle()
        return outcomes.singleOrNull() ?: SwipeOutcome.NONE
    }

    @Test
    fun aQuickShortFlickCountsAboveTheFlickSpeedSetEvenInAnOpenSession() {
        show()
        assertEquals("default 400 dp/s", SwipeOutcome.DELETE, quickShortFlick())
        config = config.copy(flingVelocityDp = 1600f)
        composeRule.waitForIdle()
        assertEquals("1600 dp/s: too slow, springs back", SwipeOutcome.NONE, quickShortFlick())
    }

    private companion object {
        const val FLICK_STEPS = 10
        const val FLICK_STEP_PX = 6f
        const val FLICK_STEP_MILLIS = 10L
        const val STEPS = 40
        const val STEP_MILLIS = 50L
        const val SLOP_ALLOWANCE_PX = 12f
    }
}
