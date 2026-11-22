package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.TrayPosition
import org.rafee_m.photo.feature.organizer.TrayStyle
import org.rafee_m.photo.feature.organizer.folders.AddFolderDialog
import org.rafee_m.photo.feature.organizer.folders.DropTargets
import org.rafee_m.photo.feature.organizer.folders.FolderBrowserState
import org.rafee_m.photo.feature.organizer.swipe.SwipeOutcome
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreen
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreenState
import org.rafee_m.photo.feature.organizer.swipe.SwipeState
import org.rafee_m.photo.feature.organizer.swipe.TrayUi
import org.rafee_m.photo.feature.organizer.swipe.rememberDeckState

/** The target-folder tray on the swipe screen, driven with real taps and drags. */
@RunWith(AndroidJUnit4::class)
class FolderTrayTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val outcomes = mutableListOf<SwipeOutcome>()
    private val moves = mutableListOf<Long>()
    private val removed = mutableListOf<Long>()

    /** State, so a test can change the folders while the tray is shown. */
    private var folders by mutableStateOf(
        listOf(TargetFolder(7, "/sd/Cats", "Cats", 0), TargetFolder(8, "/sd/Trips", "Trips", 1)),
    )
    private val reorders = mutableListOf<List<Long>>()

    private fun show(
        style: TrayStyle = TrayStyle.CHIPS,
        config: SwiperConfig = SwiperConfig(),
    ) = composeRule.setContent {
        PhotoTheme(dynamicColor = false) {
            val deck = rememberDeckState()
            val targets = remember { DropTargets() }
            var currentStyle by remember { mutableStateOf(style) }
            var expanded by remember { mutableStateOf(true) }
            SwipeScreen(
                screen = SwipeScreenState.Ready(
                    SwipeState(
                        name = "Camera",
                        current = SessionItem(1, "/sd/1.jpg", "1.jpg", 1, 0, 0, MediaType.PHOTO),
                        upcoming = emptyList(),
                        total = 3,
                        undecided = 3,
                        kept = 0,
                        deleted = 0,
                        moved = 0,
                        canUndo = false,
                    ),
                ),
                config = config,
                deck = deck,
                onOutcome = { outcomes += it },
                onClose = {},
                onOpenReview = {},
                tray = TrayUi(
                    folders = folders,
                    style = currentStyle,
                    expanded = expanded,
                    targets = targets,
                    onFolder = { deck.playMove { moves += it.id } },
                    onAdd = {},
                    onToggleExpanded = { expanded = !expanded },
                    onToggleStyle = {
                        currentStyle = if (currentStyle == TrayStyle.CHIPS) TrayStyle.GRID else TrayStyle.CHIPS
                    },
                    onRemove = { removed += it.id },
                    onReorder = { reorders += it },
                ),
                onMove = { moves += it },
            )
        }
    }

    /** Drags the card from its centre to [target] (root coordinates) and lets go. */
    private fun dragCardTo(target: Offset) {
        val card = composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD)
        val cardTopLeft = card.fetchSemanticsNode().boundsInRoot.topLeft
        card.performTouchInput {
            down(center)
            val end = target - cardTopLeft
            for (step in 1..STEPS) moveTo(center + (end - center) * (step / STEPS.toFloat()))
            up()
        }
        composeRule.waitForIdle()
    }

    private fun centerOf(tag: String) = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center

    private fun boundsOf(tag: String) = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    /** The photo inside the card's graphics layer: unlike the card's tag, its bounds move with the card. */
    private fun photoBounds() =
        composeRule.onNodeWithContentDescription("1.jpg", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private val bottomTray = SwiperConfig(trayPosition = TrayPosition.BOTTOM)

    /**
     * Holding a photo still, away from the tray's edges, must let the screen rest: no frame is requested. Before
     * the fix the chip row asked for a frame every frame while any photo was held, so `waitForIdle` never returned
     * (the test clock ran until the heap was exhausted); on a phone that is 60-120 frames a second for nothing.
     */
    @Test
    fun longPressingAFolderShowsItsCloseButtonWhichRemovesIt() {
        show()
        val cats = composeRule.onNodeWithTag(OrganizerTestTags.folderTile(7))
        composeRule.onNodeWithTag(OrganizerTestTags.folderRemove(7)).assertDoesNotExist()

        cats.performTouchInput { longClick() }
        composeRule.onNodeWithTag(OrganizerTestTags.folderRemove(7)).assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.folderRemove(8)).assertDoesNotExist()
        assertEquals("a long press is not a tap", emptyList<Long>(), moves)

        composeRule.onNodeWithTag(OrganizerTestTags.folderRemove(7)).performClick()
        assertEquals(listOf(7L), removed)
    }

    @Test
    fun tappingAFolderWhileOneShowsItsCloseButtonOnlyHidesTheButton() {
        show()
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(7)).performTouchInput { longClick() }

        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(8)).performClick()

        composeRule.onNodeWithTag(OrganizerTestTags.folderRemove(7)).assertDoesNotExist()
        assertEquals(emptyList<Long>(), moves)
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(8)).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(8L), moves)
    }

    @Test
    fun theCloseButtonWorksInTheGridToo() {
        show(TrayStyle.GRID)
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(8)).performTouchInput { longClick() }
        composeRule.onNodeWithTag(OrganizerTestTags.folderRemove(8)).performClick()
        assertEquals(listOf(8L), removed)
    }

    /** A grid cell shows another folder after the list changed: a tap must go to the folder it shows now. */
    @Test
    fun aGridCellTapGoesToTheFolderItShowsNow() {
        show(TrayStyle.GRID)
        folders = listOf(TargetFolder(8, "/sd/Trips", "Trips", 1)) // Cats removed: Trips moves into the first cell
        composeRule.waitForIdle()

        // A real touch: performClick may use the click action of the semantics, which is always current.
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(8)).performTouchInput { click() }
        composeRule.waitForIdle()

        assertEquals(listOf(8L), moves)
    }

    private val threeFolders = listOf(
        TargetFolder(7, "/sd/Cats", "Cats", 0),
        TargetFolder(8, "/sd/Dogs", "Dogs", 1),
        TargetFolder(9, "/sd/Owls", "Owls", 2),
    )

    /** Long-presses tile [from], drags it to where the centre of tile [to] was at the start, optionally lets go. */
    private fun longPressAndDrag(from: Long, to: Long, release: Boolean = true) {
        val target = centerOf(OrganizerTestTags.folderTile(to))
        val tile = composeRule.onNodeWithTag(OrganizerTestTags.folderTile(from))
        val topLeft = tile.fetchSemanticsNode().boundsInRoot.topLeft
        tile.performTouchInput {
            down(center)
            moveBy(Offset.Zero, delayMillis = viewConfiguration.longPressTimeoutMillis + LONG_PRESS_MARGIN_MILLIS)
            val end = target - topLeft
            for (step in 1..STEPS) moveTo(center + (end - center) * (step / STEPS.toFloat()))
            if (release) up()
        }
        composeRule.waitForIdle()
    }

    @Test
    fun longPressAndDragMovesAFolderForward() {
        folders = threeFolders
        show()
        longPressAndDrag(from = 7, to = 9)
        assertEquals(listOf(listOf(8L, 9L, 7L)), reorders)
        assertEquals(emptyList<Long>(), moves)
    }

    @Test
    fun longPressAndDragMovesAFolderBackward() {
        folders = threeFolders
        show()
        longPressAndDrag(from = 9, to = 7)
        assertEquals(listOf(listOf(9L, 7L, 8L)), reorders)
    }

    @Test
    fun foldersCanBeReorderedInTheGrid() {
        folders = threeFolders
        show(TrayStyle.GRID)
        longPressAndDrag(from = 7, to = 9)
        assertEquals(listOf(listOf(8L, 9L, 7L)), reorders)
    }

    /**
     * Dragging the first folder must not scroll the row: a lazy row keeps the first visible item in place by its key,
     * so without care it follows the dragged folder, the finger lands on other tiles, and the row runs away.
     */
    @Test
    fun draggingTheFirstFolderSwapsInPlaceWithoutScrollingTheRow() {
        folders = (1L..12L).map { TargetFolder(it, "/sd/Folder $it", "Folder $it", it.toInt()) }
        show()
        val firstAtStart = centerOf(OrganizerTestTags.folderTile(1))

        longPressAndDrag(from = 1, to = 2, release = false)

        assertEquals(firstAtStart.x, centerOf(OrganizerTestTags.folderTile(2)).x, 2f)
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(1)).performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(listOf((listOf(2L, 1L) + (3L..12L))), reorders)
    }

    /** While dragging, the close button is gone, the new order shows at once, and the screen can rest (no frames). */
    @Test
    fun whileDraggingTheOrderShowsAndTheCloseButtonIsGone() {
        folders = threeFolders
        show()
        val dogsAtStart = centerOf(OrganizerTestTags.folderTile(8))

        longPressAndDrag(from = 7, to = 9, release = false) // waitForIdle returns with the finger down

        composeRule.onNodeWithTag(OrganizerTestTags.folderRemove(7)).assertDoesNotExist()
        assertTrue("Dogs moved into the first place", centerOf(OrganizerTestTags.folderTile(8)).x < dogsAtStart.x)
        assertEquals("saved only when let go", emptyList<List<Long>>(), reorders)
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(7)).performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(listOf(listOf(8L, 9L, 7L)), reorders)
    }

    private fun assertOnlyTheUniversalFolderIsStarred(style: TrayStyle) {
        folders = listOf(
            TargetFolder(7, "/sd/Cats", "Cats", 0),
            TargetFolder(8, "/sd/Trips", "Trips", 1, universal = true),
        )
        show(style)
        composeRule.onNodeWithTag(OrganizerTestTags.universalStar(8), useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag(OrganizerTestTags.universalStar(7), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun universalFoldersShowAStarInTheChips() = assertOnlyTheUniversalFolderIsStarred(TrayStyle.CHIPS)

    @Test
    fun universalFoldersShowAStarInTheGrid() = assertOnlyTheUniversalFolderIsStarred(TrayStyle.GRID)

    @Test
    fun holdingAPhotoStillLetsTheScreenRest() {
        show()
        val card = composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD)
        card.performTouchInput {
            down(center)
            moveBy(Offset(0f, -height * 0.1f))
        }
        composeRule.waitForIdle() // returns only once no more frames are wanted
        card.performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(emptyList<SwipeOutcome>(), outcomes)
    }

    @Test
    fun holdingAPhotoAtTheRowsRightEndScrollsItToTheLastFolder() {
        folders = (1L..12L).map { TargetFolder(it, "/sd/Folder $it", "Folder $it", it.toInt()) }
        show()
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(12)).assertDoesNotExist()
        val card = composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD)
        val cardTopLeft = card.fetchSemanticsNode().boundsInRoot.topLeft
        val row = boundsOf(OrganizerTestTags.folderTile(1))
        val width = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.width
        val edge = Offset(width - 4f, row.center.y) - cardTopLeft
        composeRule.mainClock.autoAdvance = false
        card.performTouchInput {
            down(center)
            for (step in 1..STEPS) moveTo(center + (edge - center) * (step / STEPS.toFloat()))
        }
        composeRule.mainClock.advanceTimeBy(EDGE_SCROLL_MILLIS)
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(12)).assertIsDisplayed()
        card.performTouchInput { up() }
        composeRule.mainClock.autoAdvance = true
    }

    /**
     * Presses the card at [from] (a fraction of its size), drags it by [by] (fractions too) and keeps holding it.
     * Returns the finger in root coordinates. Release with [letGo].
     */
    private fun holdCard(from: Offset, by: Offset): Offset {
        val card = composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD)
        val bounds = card.fetchSemanticsNode().boundsInRoot
        val start = Offset(bounds.width * from.x, bounds.height * from.y)
        val move = Offset(bounds.width * by.x, bounds.height * by.y)
        card.performTouchInput {
            down(start)
            for (step in 1..STEPS) moveTo(start + move * (step / STEPS.toFloat()))
        }
        composeRule.waitForIdle()
        return bounds.topLeft + start + move
    }

    private fun letGo() {
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).performTouchInput { up() }
        composeRule.waitForIdle()
    }

    private val cardWidth get() = boundsOf(OrganizerTestTags.SWIPE_CARD).width
    private val gap get() = with(composeRule.density) { 24.dp.toPx() }

    private fun assertNear(expected: Float, actual: Float, what: String) =
        assertEquals(what, expected, actual, TOLERANCE_PX)

    @Test
    fun tappingAFolderMovesThePhotoThere() {
        show()
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(8)).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(8L), moves)
    }

    @Test
    fun draggingThePhotoOntoAFolderMovesItThere() {
        show()
        dragCardTo(centerOf(OrganizerTestTags.folderTile(7)))
        assertEquals(listOf(7L), moves)
        assertEquals(emptyList<SwipeOutcome>(), outcomes)
    }

    @Test
    fun releasingOverTheTrayButNotOnAFolderDoesNothing() {
        show()
        // On the tray's handle row, right of the folder label: part of the tray, not a folder.
        val handle = centerOf(OrganizerTestTags.TRAY_HANDLE)
        val width = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.width
        dragCardTo(Offset(width * 0.6f, handle.y))
        assertEquals(emptyList<Long>(), moves)
        assertEquals(emptyList<SwipeOutcome>(), outcomes)
    }

    @Test
    fun theGridWorksTheSameWay() {
        show(TrayStyle.GRID)
        dragCardTo(centerOf(OrganizerTestTags.folderTile(8)))
        assertEquals(listOf(8L), moves)
    }

    @Test
    fun theTrayIsAboveThePhotoByDefault() {
        show()
        assertTrue(boundsOf(OrganizerTestTags.folderTile(7)).bottom <= boundsOf(OrganizerTestTags.SWIPE_CARD).top)
    }

    @Test
    fun theTrayCanSitBetweenThePhotoAndTheButtons() {
        show(config = bottomTray)
        val tile = boundsOf(OrganizerTestTags.folderTile(7))
        assertTrue(boundsOf(OrganizerTestTags.SWIPE_CARD).bottom <= boundsOf(OrganizerTestTags.TRAY_HANDLE).top)
        assertTrue(tile.bottom <= boundsOf(OrganizerTestTags.KEEP_BUTTON).top)
    }

    @Test
    fun draggingDownOntoAFolderBelowMovesItThere() {
        show(config = bottomTray)
        dragCardTo(centerOf(OrganizerTestTags.folderTile(8)))
        assertEquals(listOf(8L), moves)
        assertEquals(emptyList<SwipeOutcome>(), outcomes) // not an undo
    }

    @Test
    fun releasingOverATrayBelowButNotOnAFolderDoesNothing() {
        show(config = bottomTray)
        val handle = centerOf(OrganizerTestTags.TRAY_HANDLE)
        val width = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.width
        dragCardTo(Offset(width * 0.6f, handle.y))
        assertEquals(emptyList<Long>(), moves)
        assertEquals(emptyList<SwipeOutcome>(), outcomes)
    }

    @Test
    fun aTappedFolderPullsThePhotoTowardsTheTray() {
        show(config = bottomTray)
        val before = photoBounds()
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(7)).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(7L), moves)
        // Flown down out of the card area (clipped at the screen's bottom edge), not up.
        assertTrue("photo at ${photoBounds()}, was $before", photoBounds().top > before.bottom)
    }

    @Test
    fun draggedUpPastTheCarryLineThePhotoBecomesASmallPreviewBelowLeftOfTheFinger() {
        show()
        val full = cardWidth
        // From near the bottom, 60 % up (the card moves a touch-slop less): the finger is still inside the card area.
        val finger = holdCard(from = Offset(0.7f, 0.9f), by = Offset(0f, -0.6f))
        val photo = photoBounds()
        assertNear(full * CARRIED_SCALE, photo.width, "preview width")
        assertNear(finger.x - gap, photo.right, "preview right edge")
        assertNear(finger.y + gap, photo.top, "preview top edge")
        letGo()
    }

    @Test
    fun aShorterDragKeepsTheWholePhoto() {
        show()
        val full = cardWidth
        holdCard(from = Offset(0.7f, 0.9f), by = Offset(0f, -0.4f))
        assertNear(full, photoBounds().width, "photo width")
        letGo()
    }

    @Test
    fun withTheTrayBelowThePhotoIsCarriedDownAndSitsAboveLeftOfTheFinger() {
        show(config = bottomTray)
        val full = cardWidth
        val finger = holdCard(from = Offset(0.7f, 0.1f), by = Offset(0f, 0.6f))
        val photo = photoBounds()
        assertNear(full * CARRIED_SCALE, photo.width, "preview width")
        assertNear(finger.x - gap, photo.right, "preview right edge")
        assertNear(finger.y - gap, photo.bottom, "preview bottom edge")
        letGo()
    }

    @Test
    fun withTheTrayCollapsedThereIsNothingToCarryTo() {
        show()
        composeRule.onNodeWithTag(OrganizerTestTags.TRAY_HANDLE).performClick()
        val full = cardWidth
        holdCard(from = Offset(0.7f, 0.9f), by = Offset(0f, -0.6f))
        assertNear(full, photoBounds().width, "photo width")
        letGo()
    }

    @Test
    fun releasingACarriedPhotoAwayFromTheTraySkipsIt() {
        show()
        holdCard(from = Offset(0.7f, 0.9f), by = Offset(0f, -0.6f))
        assertTrue("not carried", photoBounds().width < cardWidth / 2)
        letGo()
        assertEquals(listOf(SwipeOutcome.SKIP), outcomes)
        assertEquals(emptyList<Long>(), moves)
    }

    @Test
    fun handleSwitchesStyleAndCollapsesTheTray() {
        show()
        composeRule.onNodeWithTag(OrganizerTestTags.TRAY_STYLE).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(7)).assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.TRAY_HANDLE).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.folderTile(7)).assertDoesNotExist()
    }

    @Test
    fun addFolderDialogOffersTheShownFolder() {
        var added: String? = null
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                AddFolderDialog(
                    state = FolderBrowserState(folder = "/sd/Pictures", subfolders = listOf("/sd/Pictures/Cats")),
                    onOpen = {},
                    onUp = {},
                    onAdd = { added = it },
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithText("Cats").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.USE_FOLDER).performClick()
        assertEquals("/sd/Pictures", added)
    }

    private companion object {
        const val LONG_PRESS_MARGIN_MILLIS = 100L
        const val STEPS = 20
        const val EDGE_SCROLL_MILLIS = 3_000L
        const val CARRIED_SCALE = 0.3f
        const val TOLERANCE_PX = 1.5f
    }
}
