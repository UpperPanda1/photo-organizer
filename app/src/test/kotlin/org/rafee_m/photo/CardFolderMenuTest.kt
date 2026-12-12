package org.rafee_m.photo

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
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
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.swipe.FolderMenuUi
import org.rafee_m.photo.feature.organizer.swipe.SwipeOutcome
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreen
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreenState
import org.rafee_m.photo.feature.organizer.swipe.SwipeState
import org.rafee_m.photo.feature.organizer.swipe.VideoEngine
import org.rafee_m.photo.feature.organizer.swipe.VideoState
import org.rafee_m.photo.feature.organizer.swipe.rememberDeckState
import org.robolectric.annotation.Config

/**
 * The folder list a long press on the swipe card opens: choosing a folder is a move decision without dragging the
 * photo to the tray. Shown here with no tray at all: the list does not depend on it.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp") // a phone-sized card, so the list has room below the finger
class CardFolderMenuTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val outcomes = mutableListOf<SwipeOutcome>()
    private val chosen = mutableListOf<Long>()
    private var adds = 0
    private val videoCalls = mutableListOf<String>()

    private fun item(id: Long, type: MediaType = MediaType.PHOTO) =
        SessionItem(id, "/sd/$id.jpg", "$id.jpg", 2_030_000, 0, 0, type)

    private fun folder(id: Long, path: String) = TargetFolder(id, path, path.substringAfterLast('/'), id.toInt())

    private val threeFolders = listOf(folder(3, "/sd/Trips"), folder(1, "/sd/Cats"), folder(2, "/sd/Docs"))

    private fun show(
        folders: List<TargetFolder> = threeFolders,
        current: SessionItem = item(1),
        withVideo: Boolean = false,
    ) = composeRule.setContent {
        PhotoTheme(dynamicColor = false) {
            val video = if (withVideo) remember { VideoState { FakeEngine() } } else null
            SwipeScreen(
                screen = SwipeScreenState.Ready(
                    SwipeState(
                        name = "Camera",
                        current = current,
                        upcoming = listOf(item(2)),
                        total = 10,
                        undecided = 8,
                        kept = 1,
                        deleted = 1,
                        moved = 0,
                        canUndo = true,
                    ),
                ),
                config = SwiperConfig(),
                deck = rememberDeckState(),
                onOutcome = { outcomes += it },
                onClose = {},
                onOpenReview = {},
                video = video,
                folderMenu = FolderMenuUi(folders, onFolder = { chosen += it.id }, onAdd = { adds++ }),
            )
        }
    }

    private val card get() = composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD)
    private val menu get() = composeRule.onNodeWithTag(OrganizerTestTags.CARD_FOLDER_MENU)

    private fun longPressCard(at: (Offset, Offset) -> Offset = { center, _ -> center }) {
        card.performTouchInput { longClick(at(center, Offset(width.toFloat(), height.toFloat()))) }
        composeRule.waitForIdle()
    }

    @Test
    fun aLongPressAnywhereOnThePhotoListsTheSessionsFoldersInTheirOrder() {
        show()
        menu.assertDoesNotExist()
        longPressCard { _, size -> Offset(size.x * 0.2f, size.y * 0.15f) } // not only the middle
        menu.assertIsDisplayed()
        val tops = threeFolders.map { tagBounds(OrganizerTestTags.cardFolder(it.id)).top }
        assertEquals(tops.sorted(), tops) // Trips, Cats, Docs: the tray's order, not by id or name
        assertTrue(outcomes.isEmpty())
    }

    @Test
    fun choosingAFolderMovesThePhotoAndClosesTheList() {
        show()
        longPressCard()
        composeRule.onNodeWithTag(OrganizerTestTags.cardFolder(2)).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(2L), chosen)
        menu.assertDoesNotExist()
    }

    @Test
    fun aTapElsewhereOnThePhotoOnlyClosesTheList() {
        show()
        longPressCard { _, size -> Offset(size.x * 0.2f, size.y * 0.15f) }
        // On a phone every touch outside a menu goes to the menu's own window, which closes the menu and keeps the
        // touch: delivered the same way here (the test rule would hand it to the screen's window directly).
        tapOutsideTheMenu()
        composeRule.waitForIdle()
        menu.assertDoesNotExist()
        assertTrue(chosen.isEmpty())
        assertTrue(outcomes.isEmpty())
    }

    @Test
    fun aTapOrASwipeNeverOpensTheList() {
        show()
        card.performTouchInput { click(center) }
        composeRule.waitForIdle()
        menu.assertDoesNotExist()
        card.performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        menu.assertDoesNotExist()
        assertEquals(listOf(SwipeOutcome.KEEP), outcomes)
    }

    @Test
    fun moreThanSixFoldersShowSixAndAHalfRowsAndTheRestScrollsIntoView() {
        val nine = (1L..9L).map { folder(it, "/sd/Folder $it") }
        show(nine)
        longPressCard { _, size -> Offset(size.x * 0.2f, size.y * 0.1f) }
        val rowHeight = tagBounds(OrganizerTestTags.cardFolder(1)).height
        val listHeight = tagBounds(OrganizerTestTags.CARD_FOLDER_MENU).height
        // Six rows, half of the seventh (owner, 2026-12-11: shows that the list scrolls) and the menu's own padding
        // (8 dp above and below).
        with(composeRule.density) {
            assertEquals(6.5f * rowHeight + 16.dp.toPx(), listHeight, 1f)
            assertEquals(48.dp.toPx(), rowHeight, 1f)
        }
        composeRule.onNodeWithTag(OrganizerTestTags.cardFolder(7)).assertIsDisplayed() // its top half peeks in
        composeRule.onNodeWithTag(OrganizerTestTags.cardFolder(8)).assertIsNotDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.cardFolder(9)).assertIsNotDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.cardFolder(9)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.cardFolder(9)).performClick()
        assertEquals(listOf(9L), chosen)
    }

    @Test
    fun aDragAfterTheLongPressClosesTheListAndStillSwipes() {
        show()
        pressAndHold()
        menu.assertIsDisplayed()
        card.performTouchInput {
            repeat(10) { moveBy(Offset(width * 0.06f, 0f)) }
            up()
        }
        composeRule.waitForIdle()
        menu.assertDoesNotExist()
        assertEquals(listOf(SwipeOutcome.KEEP), outcomes)
        assertTrue(chosen.isEmpty())
    }

    /** Battery: with the finger still down after the list opened, nothing asks for frames (waitForIdle returns). */
    @Test
    fun holdingTheFingerAfterTheListOpensLetsTheScreenRest() {
        show()
        pressAndHold()
        menu.assertIsDisplayed()
        card.performTouchInput { up() }
        composeRule.waitForIdle()
        menu.assertIsDisplayed() // letting go leaves it open
        assertTrue(outcomes.isEmpty())
    }

    @Test
    fun aSessionWithoutFoldersOffersToAddSome() {
        show(folders = emptyList())
        longPressCard()
        composeRule.onNodeWithTag(OrganizerTestTags.CARD_FOLDER_ADD).assertIsDisplayed().performClick()
        assertEquals(1, adds)
        menu.assertDoesNotExist()
    }

    @Test
    fun twoFoldersWithTheSameNameShowTheirParentFolder() {
        show(listOf(folder(1, "/sd/DCIM/Screenshots"), folder(2, "/sd/Pictures/Screenshots"), folder(3, "/sd/Cats")))
        longPressCard()
        composeRule.onNodeWithText("DCIM").assertIsDisplayed()
        composeRule.onNodeWithText("Pictures").assertIsDisplayed()
        composeRule.onNodeWithText("sd").assertDoesNotExist() // a name of its own needs no second line
    }

    @Test
    fun aReopenedMovedPhotoMarksTheFolderItIsSetToMoveTo() {
        show(current = item(1).copy(decision = Decision.MOVE, targetFolderId = 2))
        longPressCard()
        composeRule.onNodeWithTag(OrganizerTestTags.cardFolder(2)).assertIsSelected()
        composeRule.onNodeWithTag(OrganizerTestTags.cardFolder(1)).assertIsNotSelected()
    }

    @Test
    fun talkBackOffersMoveToFolderOnTheCard() {
        show()
        card.assert(
            SemanticsMatcher("long click labelled Move to folder") {
                it.config.getOrElseNullable(SemanticsActions.OnLongClick) { null }?.label == "Move to folder"
            },
        )
        card.performSemanticsAction(SemanticsActions.OnLongClick)
        composeRule.waitForIdle()
        menu.assertIsDisplayed()
    }

    /** The long press is not also a tap on a playing video (which would pause it), and it does not hide the video. */
    @Test
    fun aLongPressOnAPlayingVideoOpensTheListAndKeepsItPlaying() {
        show(current = item(1, MediaType.VIDEO), withVideo = true)
        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_PLAY).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("load"), videoCalls)
        longPressCard()
        menu.assertIsDisplayed()
        assertEquals(listOf("load"), videoCalls)
    }

    @Test
    fun withoutAFolderListALongPressDoesNothing() {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                SwipeScreen(
                    screen = SwipeScreenState.Ready(
                        SwipeState("Camera", item(1), listOf(item(2)), 10, 8, 1, 1, 0, canUndo = true),
                    ),
                    config = SwiperConfig(),
                    deck = rememberDeckState(),
                    onOutcome = { outcomes += it },
                    onClose = {},
                    onOpenReview = {},
                )
            }
        }
        longPressCard()
        menu.assertDoesNotExist()
        card.performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        assertEquals(listOf(SwipeOutcome.SKIP), outcomes)
    }

    /** A finger put down on the card's middle and held past the long-press time (no event moves the clock). */
    private fun pressAndHold() {
        var timeout = 0L
        card.performTouchInput {
            timeout = viewConfiguration.longPressTimeoutMillis
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(timeout + 100)
        composeRule.waitForIdle()
    }

    /** A tap below the open menu, given to the menu's window as Android gives it (`PopupLayout.onTouchEvent`). */
    private fun tapOutsideTheMenu() = composeRule.runOnUiThread {
        val global = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)
        val views = global.javaClass.getDeclaredField("mViews").apply { isAccessible = true }.get(global) as List<*>
        val window = views.filterIsInstance<View>().last { it.javaClass.name.endsWith("PopupLayout") }
        val y = window.height + 200f
        val now = SystemClock.uptimeMillis()
        listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
            val event = MotionEvent.obtain(now, now, action, 10f, y, 0)
            window.dispatchTouchEvent(event)
            event.recycle()
        }
    }

    private fun tagBounds(tag: String) = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private inner class FakeEngine : VideoEngine {
        private var listener: VideoEngine.Listener? = null

        override fun load(path: String, startMs: Long, listener: VideoEngine.Listener) {
            this.listener = listener
            videoCalls += "load"
            listener.onReady(60_000)
            listener.onPlayingChanged(true)
        }

        override fun play() {
            videoCalls += "play"
            listener?.onPlayingChanged(true)
        }

        override fun pause() {
            videoCalls += "pause"
            listener?.onPlayingChanged(false)
        }

        override fun seekTo(ms: Long, exact: Boolean) = Unit

        override fun setMuted(muted: Boolean) = Unit

        override fun setScrubbing(on: Boolean) = Unit

        override fun positionMs() = 0L

        override fun stop() {
            videoCalls += "stop"
        }

        override fun release() = Unit

        @Composable
        override fun Output(modifier: Modifier, keepScreenOn: Boolean) = Unit
    }
}
