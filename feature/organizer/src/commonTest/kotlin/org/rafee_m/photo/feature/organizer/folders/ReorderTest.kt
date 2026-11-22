package org.rafee_m.photo.feature.organizer.folders

import androidx.compose.ui.geometry.Offset
import org.rafee_m.photo.core.session.TargetFolder
import kotlin.test.Test
import kotlin.test.assertEquals

/** Where a folder dragged over another one ends up in the tray. */
class ReorderTest {
    private val order = listOf(1L, 2L, 3L, 4L)

    @Test
    fun draggedForwardItTakesThePlaceOfTheFolderUnderTheFinger() {
        assertEquals(listOf(2L, 3L, 1L, 4L), reordered(order, moving = 1, over = 3))
        assertEquals(listOf(2L, 3L, 4L, 1L), reordered(order, moving = 1, over = 4))
    }

    @Test
    fun draggedBackwardItTakesThePlaceOfTheFolderUnderTheFinger() {
        assertEquals(listOf(4L, 1L, 2L, 3L), reordered(order, moving = 4, over = 1))
        assertEquals(listOf(1L, 3L, 2L, 4L), reordered(order, moving = 3, over = 2))
    }

    @Test
    fun overItselfOrAnUnknownFolderNothingChanges() {
        assertEquals(order, reordered(order, moving = 2, over = 2))
        assertEquals(order, reordered(order, moving = 2, over = 9))
        assertEquals(order, reordered(order, moving = 9, over = 2))
    }

    private fun folders(vararg ids: Long) = ids.map { TargetFolder(it, "/sd/$it", "$it", 0) }

    private fun ReorderState.shown(vararg saved: Long) = arrange(folders(*saved)).map { it.id }

    @Test
    fun onlyEnteringAnotherTileMovesTheDraggedFolder() {
        val state = ReorderState()
        state.start(1, order, Offset.Zero)

        state.over(2)
        assertEquals(listOf(2L, 1L, 3L, 4L), state.shown(1, 2, 3, 4))
        // Still reported over 2 (its bounds are not updated until the next layout): no swap back.
        state.over(2)
        assertEquals(listOf(2L, 1L, 3L, 4L), state.shown(1, 2, 3, 4))
        state.over(1)
        state.over(null)
        state.over(4)

        assertEquals(listOf(2L, 3L, 4L, 1L), state.shown(1, 2, 3, 4))
    }

    @Test
    fun theNewOrderIsSavedOnceAndShownUntilTheSavedFoldersCatchUp() {
        val state = ReorderState()
        state.start(1, order, Offset.Zero)
        state.over(3)

        assertEquals(listOf(2L, 3L, 1L, 4L), state.end(order))
        assertEquals(null, state.dragging)
        state.settle(order) // the old order is still saved: keep showing the new one
        assertEquals(listOf(2L, 3L, 1L, 4L), state.shown(1, 2, 3, 4))
        state.settle(listOf(2L, 3L, 1L, 4L))
        assertEquals(listOf(1L, 2L, 3L, 4L), state.shown(1, 2, 3, 4), "back to the saved folders")
    }

    @Test
    fun aDragThatEndsWhereItStartedSavesNothing() {
        val state = ReorderState()
        state.start(3, order, Offset.Zero)
        state.over(4)
        state.over(3) // back over itself: stays after 4
        state.over(4) // entering 4 again: back in front of it

        assertEquals(null, state.end(order))
        assertEquals(listOf(1L, 2L, 3L, 4L), state.shown(1, 2, 3, 4))
    }
}
