package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.swipe.CardActions
import org.rafee_m.photo.feature.organizer.swipe.StripItem
import org.rafee_m.photo.feature.organizer.swipe.StripUi
import org.rafee_m.photo.feature.organizer.swipe.SwipeOutcome
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreen
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreenState
import org.rafee_m.photo.feature.organizer.swipe.SwipeState
import org.rafee_m.photo.feature.organizer.swipe.rememberDeckState
import org.robolectric.annotation.Config

/** The swipe screen with real gestures: which decision each swipe and button produces. */
@RunWith(AndroidJUnit4::class)
class SwipeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val outcomes = mutableListOf<SwipeOutcome>()

    private fun item(id: Long) = SessionItem(id, "/sd/$id.jpg", "$id.jpg", 2_030_000, 0, 0, MediaType.PHOTO)

    private fun state(current: SessionItem? = item(1), canUndo: Boolean = true) = SwipeState(
        name = "Camera",
        current = current,
        upcoming = listOf(item(2)),
        total = 10,
        undecided = 8,
        kept = 1,
        deleted = 1,
        moved = 0,
        canUndo = canUndo,
    )

    private val jumps = mutableListOf<Int>()
    private val openedElsewhere = mutableListOf<Long>()
    private val fullScreen = mutableListOf<Long>()
    private val sorts = mutableListOf<SortChoice>()

    private fun show(state: SwipeState, config: SwiperConfig = SwiperConfig()) = composeRule.setContent {
        PhotoTheme(dynamicColor = false) {
            SwipeScreen(
                screen = SwipeScreenState.Ready(state),
                config = config,
                deck = rememberDeckState(),
                onOutcome = { outcomes += it },
                onClose = {},
                onOpenReview = {},
                strip = StripUi(expanded = true, onToggleExpanded = {}, onJump = { jumps += it }),
                onSort = { sorts += it },
                card = CardActions(
                    onOpenElsewhere = { openedElsewhere += it.id },
                    onFullScreen = { fullScreen += it.id },
                ),
            )
        }
    }

    private fun swipe(gesture: androidx.compose.ui.test.TouchInjectionScope.() -> Unit) {
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).performTouchInput(gesture)
        composeRule.waitForIdle()
    }

    @Test
    fun eachSwipeDirectionMakesItsDecision() {
        show(state())
        swipe { swipeRight() }
        assertEquals(listOf(SwipeOutcome.KEEP), outcomes)
    }

    @Test
    fun swipeLeftDeletes() {
        show(state())
        swipe { swipeLeft() }
        assertEquals(listOf(SwipeOutcome.DELETE), outcomes)
    }

    @Test
    fun swipeUpSkipsAndDownUndoes() {
        show(state())
        swipe { swipeUp() }
        assertEquals(listOf(SwipeOutcome.SKIP), outcomes)
    }

    @Test
    fun swipeDownUndoes() {
        show(state())
        swipe { swipeDown() }
        assertEquals(listOf(SwipeOutcome.UNDO), outcomes)
    }

    @Test
    fun swappedDirectionsMakeRightDelete() {
        show(state(), SwiperConfig(swapDirections = true))
        swipe { swipeRight() }
        assertEquals(listOf(SwipeOutcome.DELETE), outcomes)
    }

    /**
     * Each hint sits on the side of the card that its drag uncovers: dragging right shows more of the card's left
     * side, so the right-swipe hint is at the left edge; left at the right edge; down at the top; up at the bottom.
     */
    @Test
    @Config(qualifiers = PHONE) // a phone-sized card: on Robolectric's small default screen it is only 254 dp tall
    fun hintIconsSitOnTheSideTheDragUncovers() {
        show(state())
        val photo = composeRule.onNodeWithContentDescription("1.jpg").fetchSemanticsNode().boundsInRoot
        fun hint(tag: String) = composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val third = photo.width / 3

        assertTrue(hint(OrganizerTestTags.HINT_RIGHT).center.x < photo.left + third)
        assertTrue(hint(OrganizerTestTags.HINT_LEFT).center.x > photo.right - third)
        assertTrue(hint(OrganizerTestTags.HINT_DOWN).center.y < photo.top + photo.height / 3)
        assertTrue(hint(OrganizerTestTags.HINT_UP).center.y > photo.bottom - photo.height / 3)
        // Keep and delete sit at 70 % of the card's height from its bottom; up and down are centred across.
        val sideHintY = photo.bottom - photo.height * 0.7f
        assertEquals(sideHintY, hint(OrganizerTestTags.HINT_RIGHT).center.y, 2f)
        assertEquals(sideHintY, hint(OrganizerTestTags.HINT_LEFT).center.y, 2f)
        assertEquals(photo.center.x, hint(OrganizerTestTags.HINT_DOWN).center.x, 2f)
    }

    @Test
    fun buttonsMakeTheSameDecisions() {
        show(state())
        composeRule.onNodeWithTag(OrganizerTestTags.UNDO_BUTTON).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.KEEP_BUTTON).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(SwipeOutcome.UNDO, SwipeOutcome.KEEP), outcomes)
    }

    /**
     * The decision of a card that is flying off is made when it is gone. An undo or a jump in between would act on the
     * photo before, or cancel the flight and lose the decision.
     */
    @Test
    fun undoAndTheStripWaitUntilTheCardFlyingOffIsGone() {
        val strip = List(3) { StripItem(it, item(it + 1L), isCurrent = it == 0) }
        show(state().copy(strip = strip))
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag(OrganizerTestTags.KEEP_BUTTON).performClick()
        composeRule.mainClock.advanceTimeBy(60) // of 180 ms

        composeRule.onNodeWithTag(OrganizerTestTags.UNDO_BUTTON).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.stripItem(2)).performClick()
        composeRule.mainClock.advanceTimeBy(1_000)

        assertEquals(listOf(SwipeOutcome.KEEP), outcomes)
        assertEquals(emptyList<Int>(), jumps)
    }

    @Test
    fun skippingTheOnlyPhotoLeftLeavesItOnScreenAndTheDeckUsable() {
        // Nothing else is undecided, so a skip changes nothing and no other card replaces this one.
        show(state().copy(upcoming = emptyList(), undecided = 1, canSkip = false))
        composeRule.onNodeWithTag(OrganizerTestTags.SKIP_BUTTON).assertIsNotEnabled()
        // The photo inside the card's graphics layer: its bounds move with the card (the card's tag does not).
        val photo = composeRule.onNodeWithContentDescription("1.jpg", useUnmergedTree = true)
        val atRest = photo.fetchSemanticsNode().boundsInRoot
        swipe { swipeUp() }
        composeRule.onNodeWithTag(OrganizerTestTags.SKIP_BUTTON).performClick()
        composeRule.waitForIdle()
        assertEquals(atRest, photo.fetchSemanticsNode().boundsInRoot)
        composeRule.onNodeWithTag(OrganizerTestTags.KEEP_BUTTON).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(SwipeOutcome.KEEP), outcomes.filter { it != SwipeOutcome.NONE })
    }

    @Test
    fun undoIsOffWhenThereIsNothingToUndo() {
        show(state(canUndo = false))
        composeRule.onNodeWithTag(OrganizerTestTags.UNDO_BUTTON).assertIsNotEnabled()
    }

    @Test
    fun theCardShowsOnlyTheDetailsChosenInTheSettings() {
        show(state(), SwiperConfig(showFileName = false, showDate = false))
        composeRule.onNodeWithText("1.jpg").assertDoesNotExist()
        composeRule.onNodeWithText("2.0 MB").assertIsDisplayed() // the whole line: size alone, no date
    }

    @Test
    fun aCardWithNoDetailsChosenHasNoDetailsLine() {
        show(state(), SwiperConfig(showFileName = false, showDate = false, showSize = false))
        composeRule.onNodeWithText("1.jpg").assertDoesNotExist()
        composeRule.onNodeWithText("MB", substring = true).assertDoesNotExist()
    }

    @Test
    fun theOpenInAnotherAppButtonOpensTheTopPhoto() {
        show(state())
        composeRule.onNodeWithTag(OrganizerTestTags.CARD_OPEN_ELSEWHERE).assertIsDisplayed().performClick()
        assertEquals(listOf(1L), openedElsewhere)
        assertEquals(emptyList<SwipeOutcome>(), outcomes) // a tap on the button is not a swipe
    }

    @Test
    fun theOpenInAnotherAppButtonCanBeTurnedOff() {
        show(state(), SwiperConfig(showOpenWithButton = false))
        composeRule.onNodeWithTag(OrganizerTestTags.CARD_OPEN_ELSEWHERE).assertDoesNotExist()
        composeRule.onNodeWithTag(OrganizerTestTags.CARD_FULL_SCREEN).assertExists() // the other button stays
    }

    @Test
    fun theFullScreenButtonOpensTheTopPhotoAndCanBeTurnedOff() {
        show(state())
        composeRule.onNodeWithTag(OrganizerTestTags.CARD_FULL_SCREEN).assertIsDisplayed().performClick()
        assertEquals(listOf(1L), fullScreen)
    }

    @Test
    fun theFullScreenButtonCanBeTurnedOff() {
        show(state(), SwiperConfig(showFullScreenButton = false))
        composeRule.onNodeWithTag(OrganizerTestTags.CARD_FULL_SCREEN).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = PHONE)
    fun aSwipeThatStartsOnACardButtonStillSwipes() {
        show(state())
        // From the button to well past the swipe threshold (the button alone is only 48 dp wide).
        composeRule.onNodeWithTag(OrganizerTestTags.CARD_OPEN_ELSEWHERE).performTouchInput {
            this.swipe(center, center + Offset(width * 8f, 0f))
        }
        composeRule.waitForIdle()
        assertEquals(listOf(SwipeOutcome.KEEP), outcomes)
        assertEquals(emptyList<Long>(), openedElsewhere)
    }

    /** A file that cannot be shown (deleted elsewhere, damaged, a format the phone cannot decode) says so. */
    @Test
    fun aPhotoThatCannotBeShownSaysSoAndCanStillBeDecided() {
        show(state()) // /sd/1.jpg does not exist in the test
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Can’t show this file").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(OrganizerTestTags.KEEP_BUTTON).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(SwipeOutcome.KEEP), outcomes)
    }

    @Test
    fun topBarShowsTheCountsAndTheCardItsDetails() {
        show(state())
        composeRule.onNodeWithText("8 left").assertIsDisplayed()
        composeRule.onNodeWithText("1.jpg").assertIsDisplayed()
        composeRule.onNodeWithText("2.0 MB", substring = true).assertIsDisplayed()
    }

    @Test
    fun stripOpensAnyPhotoButTheCurrentOne() {
        val decided = item(5).copy(decision = Decision.KEEP)
        show(
            state().copy(
                strip = listOf(StripItem(0, decided, false), StripItem(1, item(1), true), StripItem(2, item(2), false)),
            ),
        )
        composeRule.onNodeWithTag(OrganizerTestTags.stripItem(0)).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.stripItem(1)).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.stripItem(2)).performClick()
        assertEquals(listOf(0, 2), jumps)
    }

    /**
     * Skipping a reopened photo makes it undecided; when it is the only undecided photo it is the next card too,
     * so the same photo comes back on top. The deck must bring it back on screen and take input again.
     */
    @Test
    fun aReopenedPhotoSkippedBackToUndecidedComesBackOnScreen() {
        val reopened = item(1).copy(decision = Decision.KEEP)
        var screen by mutableStateOf(state(current = reopened).copy(upcoming = emptyList(), undecided = 0))
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                SwipeScreen(
                    screen = SwipeScreenState.Ready(screen),
                    config = SwiperConfig(),
                    deck = rememberDeckState(),
                    onOutcome = { outcome ->
                        outcomes += outcome
                        if (outcome == SwipeOutcome.SKIP) screen = screen.copy(current = item(1), undecided = 1)
                    },
                    onClose = {},
                    onOpenReview = {},
                )
            }
        }
        val photo = composeRule.onNodeWithContentDescription("1.jpg", useUnmergedTree = true)
        val atRest = photo.fetchSemanticsNode().boundsInRoot

        composeRule.onNodeWithTag(OrganizerTestTags.SKIP_BUTTON).performClick()
        composeRule.waitForIdle()

        assertEquals(atRest, photo.fetchSemanticsNode().boundsInRoot)
        composeRule.onNodeWithTag(OrganizerTestTags.KEEP_BUTTON).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(SwipeOutcome.SKIP, SwipeOutcome.KEEP), outcomes)
    }

    @Test
    fun aReopenedMovedPhotoShowsTheMoveHint() {
        show(state(current = item(1).copy(decision = Decision.MOVE, targetFolderId = 3)))
        composeRule.onNodeWithTag(OrganizerTestTags.HINT_MOVED, useUnmergedTree = true).assertExists()
    }

    @Test
    fun anUndecidedPhotoHasNoMoveHint() {
        show(state())
        composeRule.onNodeWithTag(OrganizerTestTags.HINT_MOVED, useUnmergedTree = true).assertDoesNotExist()
    }

    private fun stripState() = state().copy(
        strip = listOf(StripItem(11, item(11), false), StripItem(12, item(1), true), StripItem(13, item(13), false)),
    )

    @Test
    fun stripNumbersEachThumbnailByItsPlaceInTheSession() {
        show(stripState())
        composeRule.onNodeWithTag(OrganizerTestTags.stripNumber(12), useUnmergedTree = true).assertTextEquals("13")
        composeRule.onNodeWithTag(OrganizerTestTags.stripNumber(13), useUnmergedTree = true).assertTextEquals("14")
    }

    @Test
    fun stripNumbersAndThumbnailSizeFollowTheSettings() {
        show(stripState(), SwiperConfig(stripNumbers = false, stripThumbnailDp = 64))
        composeRule.onNodeWithTag(OrganizerTestTags.stripNumber(12), useUnmergedTree = true).assertDoesNotExist()
        val thumb = composeRule.onNodeWithTag(OrganizerTestTags.stripItem(12)).fetchSemanticsNode().size
        val px = 64 * composeRule.density.density
        assertEquals(px, thumb.width.toFloat(), 1f)
        assertEquals(px, thumb.height.toFloat(), 1f)
    }

    @Test
    fun sortMenuChangesTheOrder() {
        show(state())
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_SORT).performClick()
        composeRule.onNodeWithText("Largest first").performClick()
        assertEquals(listOf(SortChoice.LARGEST), sorts)
    }

    @Test
    fun finishedSessionOffersReview() {
        show(state(current = null))
        composeRule.onNodeWithText("All sorted").assertIsDisplayed()
        composeRule.onNodeWithText("Review and apply").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).assertDoesNotExist()
    }

    @Test
    fun aFinishedSessionCanStillUndoAndReopenFromTheStrip() {
        show(stripState().copy(current = null, strip = stripState().strip.map { it.copy(isCurrent = false) }))

        composeRule.onNodeWithTag(OrganizerTestTags.DELETE_BUTTON).assertIsNotEnabled()
        composeRule.onNodeWithTag(OrganizerTestTags.SKIP_BUTTON).assertIsNotEnabled()
        composeRule.onNodeWithTag(OrganizerTestTags.KEEP_BUTTON).assertIsNotEnabled()
        composeRule.onNodeWithTag(OrganizerTestTags.UNDO_BUTTON).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.stripItem(11)).performClick()
        // Down is undo, as on a card.
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_FINISHED).performTouchInput { swipeDown() }

        assertEquals(listOf(SwipeOutcome.UNDO, SwipeOutcome.UNDO), outcomes)
        assertEquals(listOf(11), jumps)
    }

    @Test
    fun aFinishedSessionWithNothingToUndoIgnoresASwipeDown() {
        show(state(current = null, canUndo = false))
        composeRule.onNodeWithTag(OrganizerTestTags.UNDO_BUTTON).assertIsNotEnabled()
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_FINISHED).performTouchInput { swipeDown() }
        assertEquals(emptyList<SwipeOutcome>(), outcomes)
    }

    private companion object {
        const val PHONE = "w411dp-h891dp"
    }
}
