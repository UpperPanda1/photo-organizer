package org.rafee_m.photo.core.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class SessionEngineTest {
    private fun item(id: Long, decision: Decision = Decision.UNDECIDED, size: Long = id * 10) = SessionItem(
        id = id,
        path = "/p/$id.jpg",
        name = "$id.jpg",
        sizeBytes = size,
        dateTaken = id,
        dateModified = id,
        type = MediaType.PHOTO,
        decision = decision,
        targetFolderId = if (decision == Decision.MOVE) FOLDER else null,
    )

    private fun engine(count: Int, cursor: Int = 0, undoLimit: Int = 50) =
        SessionEngine((1L..count).map { item(it) }, cursor, undoLimit)

    @Test
    fun decidingMovesToTheNextItemAndCounts() {
        val engine = engine(3)
        assertTrue(engine.decide(Decision.KEEP))
        assertTrue(engine.decide(Decision.DELETE))
        assertTrue(engine.decide(Decision.MOVE, FOLDER))

        assertTrue(engine.isFinished)
        assertNull(engine.current)
        assertEquals(listOf(1, 1, 1, 0), DECISIONS.map { engine.totals.count(it) })
        assertEquals(20L, engine.totals.bytes(Decision.DELETE))
        assertEquals(30L, engine.totals.bytes(Decision.MOVE))
        assertEquals(FOLDER, engine.itemAt(2).targetFolderId)
        assertFalse(engine.decide(Decision.KEEP))
    }

    @Test
    fun moveNeedsAFolderAndOtherDecisionsMustNotHaveOne() {
        val engine = engine(1)
        assertFailsWith<IllegalArgumentException> { engine.decide(Decision.MOVE) }
        assertFailsWith<IllegalArgumentException> { engine.decide(Decision.KEEP, FOLDER) }
        assertFailsWith<IllegalArgumentException> { engine.decide(Decision.UNDECIDED) }
    }

    @Test
    fun skippedItemsComeBackAfterTheLastItem() {
        val engine = engine(3)
        engine.skip() // 1 stays undecided
        engine.decide(Decision.KEEP) // 2
        engine.decide(Decision.KEEP) // 3
        assertEquals(1L, engine.current?.id)
        assertFalse(engine.skip(), "the only undecided item cannot be skipped")
        engine.decide(Decision.DELETE)
        assertTrue(engine.isFinished)
    }

    @Test
    fun undoRestoresDecisionCountersAndPosition() {
        val engine = engine(3)
        engine.decide(Decision.DELETE)
        engine.skip()
        engine.decide(Decision.MOVE, FOLDER)

        assertTrue(engine.undo())
        assertEquals(3L, engine.current?.id)
        assertEquals(0, engine.totals.count(Decision.MOVE))
        assertEquals(0L, engine.totals.bytes(Decision.MOVE))
        assertTrue(engine.undo()) // the skip
        assertEquals(2L, engine.current?.id)
        assertTrue(engine.undo())
        assertEquals(1L, engine.current?.id)
        assertEquals(3, engine.totals.count(Decision.UNDECIDED))
        assertFalse(engine.undo())
        assertFalse(engine.canUndo)
    }

    @Test
    fun undoLogKeepsOnlyTheMostRecentActions() {
        val engine = engine(5, undoLimit = 2)
        repeat(4) { engine.decide(Decision.KEEP) }
        assertTrue(engine.undo())
        assertTrue(engine.undo())
        assertFalse(engine.undo())
        assertEquals(2, engine.totals.count(Decision.KEEP))
    }

    @Test
    fun savedCursorIsCorrectedToAnUndecidedItem() {
        val items = listOf(item(1), item(2, Decision.KEEP), item(3))
        assertEquals(2, SessionEngine(items, cursor = 1).cursor)
        assertEquals(0, SessionEngine(items, cursor = 99).cursor)
        assertEquals(1, SessionEngine(listOf(item(1, Decision.KEEP)), cursor = 0).cursor)
        assertTrue(SessionEngine(emptyList()).isFinished)
    }

    @Test
    fun upcomingListsOnlyUndecidedItemsAfterTheCurrentOne() {
        val items = listOf(item(1), item(2, Decision.KEEP), item(3), item(4), item(5))
        assertEquals(listOf(3L, 4L), SessionEngine(items).upcoming(2).map { it.id })
    }

    @Test
    fun upcomingWrapsRoundToSkippedItemsInTheOrderTheyWillBeShown() {
        val engine = engine(4)
        engine.skip() // 1
        engine.skip() // 2
        engine.decide(Decision.KEEP) // 3, now on 4
        assertEquals(listOf(1L, 2L), engine.upcoming(5).map { it.id })
        assertEquals(emptyList(), SessionEngine(listOf(item(1))).upcoming(3))
    }

    @Test
    fun jumpingToAnUndecidedItemKeepsUndoWorking() {
        val engine = engine(4)
        engine.decide(Decision.KEEP) // 1
        assertFalse(engine.jumpTo(9))
        assertFalse(engine.jumpTo(1), "already current")
        assertTrue(engine.jumpTo(3))
        assertEquals(4L, engine.current?.id)
        assertTrue(engine.hasChanges, "the new position is worth saving")

        engine.decide(Decision.DELETE) // 4, then on to the next undecided (wraps to 2)
        assertEquals(2L, engine.current?.id)
        engine.undo()
        assertEquals(4L, engine.current?.id)
    }

    /** Keeps 1, 2 and 3 of five photos (dates ascending, the session's order); the current photo is 4. */
    private fun keptThree(): SessionEngine {
        val engine = SessionEngine((1L..5).map { item(it) }, order = SortOrder(SortField.DATE_TAKEN, ascending = true))
        repeat(3) { engine.decide(Decision.KEEP) }
        return engine
    }

    @Test
    fun aDecidedPhotoCanBeReopenedAndReDecidedThenTheDeckReturns() {
        val engine = keptThree()
        assertFalse(engine.isRevisiting)

        assertTrue(engine.jumpTo(1))
        assertEquals(2L, engine.current?.id)
        assertEquals(Decision.KEEP, engine.current?.decision)
        assertTrue(engine.isRevisiting)
        assertEquals(listOf(4L, 5L), engine.upcoming(3).map { it.id }, "next comes the photo to return to")

        assertTrue(engine.decide(Decision.DELETE))

        assertEquals(Decision.DELETE, engine.itemAt(1).decision)
        assertEquals(4L, engine.current?.id)
        assertFalse(engine.isRevisiting)
        assertEquals(listOf(2, 1), listOf(Decision.KEEP, Decision.DELETE).map { engine.totals.count(it) })
    }

    @Test
    fun skippingAReopenedPhotoMakesItUndecidedInItsPlaceAndReturns() {
        val engine = keptThree()
        engine.jumpTo(0) // id 1

        assertTrue(engine.skip())

        assertEquals(listOf(2L, 3L, 1L, 4L, 5L), engine.ids()) // date 1 sorts before 4 and 5
        assertEquals(4L, engine.current?.id)
        assertEquals(3, engine.totals.count(Decision.UNDECIDED))
        assertEquals(listOf(5L, 1L), engine.upcoming(3).map { it.id }) // after the last photo, round to 1
    }

    @Test
    fun undoingARedecisionReopensThePhotoAndStillReturns() {
        val engine = keptThree()
        engine.jumpTo(1)
        engine.decide(Decision.DELETE)

        assertTrue(engine.undo())
        assertEquals(2L, engine.current?.id)
        assertEquals(Decision.KEEP, engine.current?.decision)
        assertTrue(engine.isRevisiting)

        engine.decide(Decision.MOVE, FOLDER)
        assertEquals(4L, engine.current?.id)
    }

    @Test
    fun undoingASkipOfAReopenedPhotoRestoresItsDecision() {
        val engine = keptThree()
        engine.jumpTo(0)
        engine.skip()

        assertTrue(engine.undo())

        assertEquals(1L, engine.current?.id)
        assertEquals(Decision.KEEP, engine.current?.decision)
        assertEquals(2, engine.totals.count(Decision.UNDECIDED)) // 4 and 5; 1 is kept again
    }

    @Test
    fun reopeningAnotherDecidedPhotoKeepsThePlaceToReturnTo() {
        val engine = keptThree()
        engine.jumpTo(0)
        engine.jumpTo(2)
        engine.decide(Decision.DELETE)
        assertEquals(4L, engine.current?.id)
    }

    @Test
    fun whileReopenedThePlaceToReturnToIsWhatIsSaved() {
        val engine = keptThree()
        engine.drainChanges()
        engine.jumpTo(0)
        assertFalse(engine.hasChanges, "nothing to save: a restart resumes at the same photo")
        assertEquals(3, engine.drainChanges().cursor)
    }

    @Test
    fun aFinishedSessionCanReopenAPhoto() {
        val engine = engine(2)
        engine.decide(Decision.KEEP)
        engine.decide(Decision.KEEP)
        assertTrue(engine.isFinished)

        assertTrue(engine.jumpTo(0))
        assertFalse(engine.isFinished)
        assertTrue(engine.upcoming(2).isEmpty())
        engine.decide(Decision.DELETE)
        assertTrue(engine.isFinished)

        engine.jumpTo(1)
        engine.skip() // undecided again: the only photo left, so it is current
        assertEquals(2L, engine.current?.id)
        assertFalse(engine.isRevisiting)
    }

    @Test
    fun removingAppliedItemsUpdatesCountsPositionAndPendingSaves() {
        val engine = engine(5)
        engine.decide(Decision.DELETE) // 1
        engine.decide(Decision.KEEP) // 2
        engine.decide(Decision.DELETE) // 3, now on 4

        engine.remove(setOf(1L, 3L))

        assertEquals(listOf(2L, 4L, 5L), (0 until engine.size).map { engine.itemAt(it).id })
        assertEquals(4L, engine.current?.id)
        assertEquals(0, engine.totals.count(Decision.DELETE))
        assertEquals(0L, engine.totals.bytes(Decision.DELETE))
        assertEquals(2, engine.totals.count(Decision.UNDECIDED))
        assertFalse(engine.canUndo, "undo entries point at positions that no longer exist")
        assertEquals(listOf(2L), engine.drainChanges().items.map { it.id }, "removed items are not saved again")
    }

    @Test
    fun removingEverythingFinishesTheSession() {
        val engine = engine(2)
        engine.remove(setOf(1L, 2L))
        assertTrue(engine.isFinished)
        assertEquals(0, engine.size)
    }

    @Test
    fun reviewEditReopensAFinishedSessionAndForgetsUndo() {
        val engine = engine(2)
        engine.decide(Decision.KEEP)
        engine.decide(Decision.KEEP)

        engine.setDecision(0, Decision.UNDECIDED)

        assertEquals(1L, engine.current?.id)
        assertFalse(engine.canUndo)
        assertEquals(1, engine.totals.count(Decision.UNDECIDED))
    }

    @Test
    fun reviewEditOfTheCurrentItemMovesOn() {
        val engine = engine(2)
        engine.setDecision(0, Decision.DELETE)
        assertEquals(2L, engine.current?.id)
    }

    @Test
    fun resortReordersOnlyUndecidedItems() {
        val engine = engine(5) // dates 1..5, positions 0..4
        engine.decide(Decision.KEEP) // id 1 stays at position 0
        engine.skip() // id 2 undecided
        engine.decide(Decision.DELETE) // id 3 stays at position 2

        engine.resort(SortOrder(SortField.DATE_TAKEN, ascending = false), seed = 0)

        assertEquals(listOf(1L, 5L, 3L, 4L, 2L), (0 until engine.size).map { engine.itemAt(it).id })
        assertEquals(5L, engine.current?.id)
        assertFalse(engine.canUndo)
    }

    /** Sizes 10..60; keeps 1 and 2, then re-sorts the rest by size, largest first: [1K, 2K, 6, 5, 4, 3]. */
    private fun keptTwoThenSortedBySize(): SessionEngine {
        val engine = SessionEngine((1L..6).map { item(it) }, order = SortOrder(SortField.DATE_TAKEN, ascending = true))
        engine.decide(Decision.KEEP)
        engine.decide(Decision.KEEP)
        engine.resort(SortOrder(SortField.SIZE, ascending = false), seed = 0)
        engine.drainChanges()
        return engine
    }

    private fun SessionEngine.ids() = (0 until size).map { itemAt(it).id }

    @Test
    fun aBatchDecisionChangesEachChosenItemAndForgetsUndo() {
        val engine = engine(5)
        engine.decide(Decision.KEEP) // 1
        engine.decide(Decision.KEEP) // 2

        engine.setDecisions(setOf(1L, 3L, 5L), Decision.MOVE, FOLDER)

        assertEquals(
            listOf(Decision.MOVE, Decision.KEEP, Decision.MOVE, Decision.UNDECIDED, Decision.MOVE),
            (0 until engine.size).map { engine.itemAt(it).decision },
        )
        assertEquals(FOLDER, engine.itemAt(4).targetFolderId)
        assertEquals(4L, engine.current?.id) // the current photo was decided: the next undecided one
        assertEquals(3, engine.totals.count(Decision.MOVE))
        assertFalse(engine.canUndo)
        assertEquals(setOf(1L, 2L, 3L, 5L), engine.drainChanges().items.map { it.id }.toSet())
    }

    @Test
    fun aBatchMadeUndecidedLandsWhereOneByOneWouldPutThem() {
        // Sizes 10..60 re-sorted by size after keeping 1 and 2: [1K, 2K, 6, 5, 4, 3]; then 6 and 4 deleted.
        fun prepared() = keptTwoThenSortedBySize().apply {
            decide(Decision.DELETE) // 6
            skip() // 5
            decide(Decision.DELETE) // 4
        }
        val batch = prepared()
        val oneByOne = prepared()

        batch.setDecisions(setOf(1L, 6L, 4L), Decision.UNDECIDED)
        listOf(1L, 6L, 4L).forEach { id ->
            oneByOne.setDecision((0 until oneByOne.size).first { oneByOne.itemAt(it).id == id }, Decision.UNDECIDED)
        }

        assertEquals(oneByOne.ids(), batch.ids())
        assertEquals(listOf(2L, 6L, 5L, 4L, 3L, 1L), batch.ids()) // in size order among the undecided
        assertEquals(oneByOne.current?.id, batch.current?.id)
        assertEquals(batch.ids(), batch.drainChanges().order)
    }

    @Test
    fun aBatchMadeUndecidedWithNoOtherUndecidedLeftIsSortedInItsOwnPlaces() {
        // Re-sorted mid-way, then everything decided: [1K, 2K, 6, 5, 4, 3] all decided, by size largest first.
        val engine = keptTwoThenSortedBySize()
        repeat(4) { engine.decide(Decision.DELETE) }
        engine.drainChanges()

        engine.setDecisions(setOf(1L, 2L, 4L, 6L), Decision.UNDECIDED)

        // The four take the four slots they had (0, 1, 2, 4), in size order; 5 and 3 stay where they are.
        assertEquals(listOf(6L, 4L, 2L, 5L, 1L, 3L), engine.ids())
        assertEquals(6L, engine.current?.id)
        assertEquals(engine.ids(), engine.drainChanges().order)
    }

    @Test
    fun aBatchMadeUndecidedInRandomOrderStaysInPlace() {
        val engine = SessionEngine((1L..4).map { item(it) }, order = SortOrder(SortField.RANDOM))
        engine.decide(Decision.KEEP)
        engine.decide(Decision.KEEP)
        engine.setDecisions(setOf(1L, 2L), Decision.UNDECIDED)
        assertEquals(listOf(1L, 2L, 3L, 4L), engine.ids())
        assertEquals(3L, engine.current?.id) // the current photo stays current while undecided
    }

    @Test
    fun restartMakesEveryItemUndecidedInTheSessionsOrderFromTheFirst() {
        val engine = keptTwoThenSortedBySize() // [1K, 2K, 6, 5, 4, 3], sorted by size, largest first
        engine.decide(Decision.DELETE) // 6
        engine.decide(Decision.MOVE, FOLDER) // 5

        engine.restart(SortOrder(SortField.SIZE, ascending = false), seed = 0)

        assertEquals(listOf(6L, 5L, 4L, 3L, 2L, 1L), engine.ids()) // all of them in that order now
        assertTrue((0 until engine.size).all { engine.itemAt(it).decision == Decision.UNDECIDED })
        assertEquals(null, engine.itemAt(1).targetFolderId)
        assertEquals(6L, engine.current?.id)
        assertEquals(engine.size, engine.totals.count(Decision.UNDECIDED))
        assertFalse(engine.canUndo, "undo cannot reach across a restart")
        val changes = engine.drainChanges()
        assertEquals(setOf(1L, 2L, 5L, 6L), changes.items.map { it.id }.toSet()) // only those that were decided
        assertEquals(listOf(6L, 5L, 4L, 3L, 2L, 1L), changes.order)
        assertEquals(0, changes.cursor)
    }

    @Test
    fun restartingAReopenedItemForgetsWhereTheDeckWouldReturn() {
        val engine = engine(3)
        engine.decide(Decision.KEEP)
        engine.jumpTo(0) // reopened: would return to 2 afterwards

        engine.restart(SortOrder(SortField.DATE_TAKEN, ascending = true), seed = 0)

        assertEquals(1L, engine.current?.id)
        assertFalse(engine.isRevisiting)
        engine.decide(Decision.KEEP)
        assertEquals(2L, engine.current?.id) // simply the next one
    }

    @Test
    fun anItemSetBackToUndecidedGoesToItsPlaceInTheCurrentOrder() {
        val engine = keptTwoThenSortedBySize()
        assertEquals(listOf(1L, 2L, 6L, 5L, 4L, 3L), engine.ids())

        engine.setDecision(1, Decision.UNDECIDED) // id 2, size 20: smaller than every undecided item

        assertEquals(listOf(1L, 6L, 5L, 4L, 3L, 2L), engine.ids())
        assertEquals(6L, engine.current?.id) // the current photo stays current
        assertEquals(listOf(1L, 6L, 5L, 4L, 3L, 2L), engine.drainChanges().order) // the new order is saved
    }

    @Test
    fun anItemSetBackToUndecidedLandsBetweenUndecidedItems() {
        val engine = keptTwoThenSortedBySize()
        engine.decide(Decision.DELETE) // id 6
        engine.decide(Decision.DELETE) // id 5; current is 4 (size 40)
        engine.setDecision(0, Decision.MOVE, FOLDER) // id 1 decided differently: stays put
        assertEquals(listOf(1L, 2L, 6L, 5L, 4L, 3L), engine.ids())

        engine.setDecision(engine.ids().indexOf(6L), Decision.UNDECIDED) // size 60: before 4

        assertEquals(listOf(1L, 2L, 5L, 6L, 4L, 3L), engine.ids())
        assertEquals(4L, engine.current?.id)
    }

    @Test
    fun inARandomOrderAnItemSetBackToUndecidedStaysWhereItIs() {
        val engine = SessionEngine((1L..4).map { item(it) }, order = SortOrder(SortField.RANDOM))
        engine.decide(Decision.KEEP)
        engine.drainChanges()

        engine.setDecision(0, Decision.UNDECIDED)

        assertEquals(listOf(1L, 2L, 3L, 4L), engine.ids())
        assertEquals(null, engine.drainChanges().order)
    }

    @Test
    fun undoRestoresAnItemWhereItWas() {
        val engine = keptTwoThenSortedBySize()
        engine.decide(Decision.KEEP) // id 6
        engine.undo()
        assertEquals(listOf(1L, 2L, 6L, 5L, 4L, 3L), engine.ids())
        assertEquals(6L, engine.current?.id)
    }

    @Test
    fun movesIntoARemovedFolderBecomeUndecidedInTheirPlace() {
        val engine = SessionEngine((1L..5).map { item(it) }, order = SortOrder(SortField.DATE_TAKEN, ascending = true))
        engine.decide(Decision.MOVE, FOLDER) // 1
        engine.decide(Decision.MOVE, OTHER_FOLDER) // 2
        engine.decide(Decision.MOVE, FOLDER) // 3; current is 4
        engine.drainChanges()

        assertEquals(2, engine.undecideMovesTo(FOLDER))

        // 1 and 3 are undecided again and, by date, belong in front of 4; 2 keeps its move.
        assertEquals(listOf(2L, 1L, 3L, 4L, 5L), engine.ids())
        assertEquals(Decision.MOVE, engine.itemAt(0).decision)
        assertEquals(listOf(Decision.UNDECIDED, Decision.UNDECIDED), (1..2).map { engine.itemAt(it).decision })
        assertEquals(4L, engine.current?.id, "the current photo stays")
        assertEquals(4, engine.totals.count(Decision.UNDECIDED))
        assertFalse(engine.canUndo)
        assertEquals(setOf(1L, 3L), engine.drainChanges().items.map { it.id }.toSet())
        assertEquals(0, engine.undecideMovesTo(FOLDER))
    }

    /**
     * Removing a folder from the tray runs on the main thread: in a large session with thousands of photos set to move
     * into it, one placement of O(items) per photo froze the screen for seconds. Done in one pass now.
     */
    @Test
    fun removingAFolderWithThousandsOfMovesTakesOnePass() {
        val count = 40_000L
        // Every second photo set to move into the folder; the others undecided, all in date order.
        val items = (1L..count).map { item(it, if (it % 2 == 0L) Decision.MOVE else Decision.UNDECIDED) }
        val engine = SessionEngine(items, order = SortOrder(SortField.DATE_TAKEN, ascending = true))

        val started = TimeSource.Monotonic.markNow()
        assertEquals((count / 2).toInt(), engine.undecideMovesTo(FOLDER))
        val took = started.elapsedNow()

        assertEquals((1L..count).toList(), engine.ids(), "each photo back in its place by date")
        assertEquals(count.toInt(), engine.totals.count(Decision.UNDECIDED))
        assertEquals(1L, engine.current?.id)
        // The one-pass version takes milliseconds; one placement per photo took many seconds here.
        assertTrue(took < 1.seconds, "took $took")
    }

    @Test
    fun removingTheFolderOfAFinishedSessionReopensIt() {
        val engine = engine(2)
        engine.decide(Decision.MOVE, FOLDER)
        engine.decide(Decision.KEEP)
        assertTrue(engine.isFinished)

        engine.undecideMovesTo(FOLDER)

        assertEquals(1L, engine.current?.id)
    }

    @Test
    fun changesAreHandedOverOnceWithTheLatestStateOnly() {
        val engine = engine(3)
        assertFalse(engine.hasChanges)
        engine.decide(Decision.KEEP)
        engine.undo()
        engine.decide(Decision.DELETE)
        assertTrue(engine.hasChanges)

        val changes = engine.drainChanges()
        assertEquals(listOf(Decision.DELETE), changes.items.map { it.decision })
        assertEquals(1, changes.cursor)
        assertNull(changes.order)
        assertFalse(engine.hasChanges)
        val nothing = engine.drainChanges()
        assertTrue(nothing.items.isEmpty() && nothing.order == null)

        engine.resort(SortOrder(SortField.NAME, ascending = false), seed = 0)
        assertEquals(listOf(1L, 3L, 2L), engine.drainChanges().order)
    }

    @Test
    fun unsavedChangesGoBackIntoTheQueueWithTheirLatestState() {
        val engine = engine(3)
        engine.decide(Decision.KEEP)
        engine.resort(SortOrder(SortField.NAME), seed = 0)
        val failed = engine.drainChanges()
        engine.setDecision(0, Decision.DELETE) // changed again while the write was failing

        engine.markUnsaved(failed)

        val retry = engine.drainChanges()
        assertEquals(listOf(Decision.DELETE), retry.items.map { it.decision })
        assertEquals(failed.order, retry.order)
        assertFalse(engine.hasChanges)
        engine.markUnsaved(SessionChanges(emptyList(), null, cursor = 0))
        assertTrue(engine.hasChanges, "the cursor must be written again")
    }

    @Test
    fun skippingAloneIsWorthSavingBecauseThePositionMoved() {
        val engine = engine(2)
        engine.skip()
        assertTrue(engine.hasChanges)
        assertEquals(1, engine.drainChanges().cursor)
    }

    private companion object {
        const val FOLDER = 7L
        const val OTHER_FOLDER = 8L
        val DECISIONS = listOf(Decision.KEEP, Decision.DELETE, Decision.MOVE, Decision.UNDECIDED)
    }
}
