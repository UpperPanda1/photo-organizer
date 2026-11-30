package org.rafee_m.photo.feature.organizer.picker

import org.rafee_m.photo.core.session.UniversalPlacement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FolderStepStateTest {
    private fun FolderStepState.universalPaths() = universal.map { it.path }
    private fun FolderStepState.selectedPaths() = selected.map { it.path }

    /** Universal Family and Docs (stored, unticked), nothing picked yet. */
    private val loaded = FolderStepState().withStoredUniversal(listOf("/sd/Family", "/sd/Docs"))

    @Test
    fun storedUniversalFoldersArriveUntickedAndUnchanged() {
        assertEquals(listOf("/sd/Family", "/sd/Docs"), loaded.universalPaths())
        assertTrue(loaded.universal.none { it.ticked })
        assertFalse(loaded.universalChanged)
    }

    @Test
    fun pickedFoldersAreTickedAndAFolderAlreadyOfferedIsNotAddedTwice() {
        val state = loaded.add(listOf("/sd/Cats", "/sd/Family", "/sd/Cats", "/sd/Apes"))
        assertEquals(listOf("/sd/Cats", "/sd/Apes"), state.selectedPaths())
        assertTrue(state.selected.all { it.ticked })
    }

    @Test
    fun pickingAFolderThatIsAlreadyOfferedTicksIt() {
        val state = loaded.add(listOf("/sd/Cats")).toggle("/sd/Cats").add(listOf("/sd/Family", "/sd/Cats"))
        assertTrue(state.universal.single { it.path == "/sd/Family" }.ticked)
        assertTrue(state.selected.single().ticked)
        assertEquals(listOf("/sd/Family", "/sd/Docs"), state.universalPaths())
    }

    @Test
    fun theSortOrdersTheSelectedFoldersAndNewOnesJoinInTheirSortedPlace() {
        val picked = loaded.add(listOf("/sd/cats", "/sd/Apes", "/sd/Dogs"))
        assertEquals(listOf("/sd/Apes", "/sd/cats", "/sd/Dogs"), picked.sort(FolderSort.NAME_ASC).selectedPaths())
        val descending = picked.sort(FolderSort.NAME_DESC)
        assertEquals(listOf("/sd/Dogs", "/sd/cats", "/sd/Apes"), descending.selectedPaths())
        val withBirds = descending.add(listOf("/sd/Birds"))
        assertEquals(listOf("/sd/Dogs", "/sd/cats", "/sd/Birds", "/sd/Apes"), withBirds.selectedPaths())
        assertEquals(listOf("/sd/cats", "/sd/Apes", "/sd/Dogs"), descending.sort(FolderSort.PICKED).selectedPaths())
    }

    @Test
    fun draggingTheSelectedFoldersMakesTheOrderManualAndNewOnesGoToTheEnd() {
        val picked = loaded.add(listOf("/sd/Apes", "/sd/Cats")).sort(FolderSort.NAME_ASC)
        val dragged = picked.reorderSelected(listOf("/sd/Cats", "/sd/Apes"))
        assertEquals(FolderSort.MANUAL, dragged.sort)
        assertEquals(listOf("/sd/Cats", "/sd/Apes", "/sd/Birds"), dragged.add(listOf("/sd/Birds")).selectedPaths())
        assertEquals(FolderSort.NAME_ASC, picked.reorderSelected(picked.selectedPaths()).sort)
    }

    @Test
    fun anUnstarredFolderMovesToSelectedInItsSortedPlaceOrToTheTopWhenOrderedByHand() {
        val picked = loaded.add(listOf("/sd/Apes", "/sd/Zoo")).toggle("/sd/Family")
        val sorted = picked.sort(FolderSort.NAME_ASC).unstar("/sd/Family")
        assertEquals(listOf("/sd/Docs"), sorted.universalPaths())
        assertEquals(listOf("/sd/Apes", "/sd/Family", "/sd/Zoo"), sorted.selectedPaths())
        assertTrue(sorted.selected.single { it.path == "/sd/Family" }.ticked, "keeps its tick")
        assertTrue(sorted.universalChanged)

        val manual = picked.reorderSelected(listOf("/sd/Zoo", "/sd/Apes")).unstar("/sd/Family")
        assertEquals(listOf("/sd/Family", "/sd/Zoo", "/sd/Apes"), manual.selectedPaths())

        val byPick = picked.unstar("/sd/Family")
        assertEquals(listOf("/sd/Apes", "/sd/Zoo", "/sd/Family"), byPick.selectedPaths())
    }

    @Test
    fun aStarredFolderBecomesUniversalAtTheEndKeepingItsTick() {
        val state = loaded.add(listOf("/sd/Cats")).star("/sd/Cats")
        assertEquals(listOf("/sd/Family", "/sd/Docs", "/sd/Cats"), state.universalPaths())
        assertTrue(state.universal.last().ticked)
        assertEquals(emptyList(), state.selectedPaths())
        assertTrue(state.universalChanged)
    }

    @Test
    fun universalChangesAreTrackedAgainstWhatIsStoredUntilSaved() {
        val moved = loaded.reorderUniversal(listOf("/sd/Docs", "/sd/Family"))
        assertTrue(moved.universalChanged)
        assertFalse(moved.reorderUniversal(listOf("/sd/Family", "/sd/Docs")).universalChanged, "back as stored")
        val removed = loaded.remove("/sd/Docs")
        assertEquals(listOf("/sd/Family"), removed.universalPaths())
        assertTrue(removed.universalChanged)
        assertFalse(removed.saved().universalChanged)
        assertEquals(listOf("/sd/Family"), removed.saved().universalPaths())
    }

    @Test
    fun aStoredChangeReplacesTheListOnlyWhileNothingIsPending() {
        val ticked = loaded.toggle("/sd/Docs")
        val updated = ticked.withStoredUniversal(listOf("/sd/Docs", "/sd/New"))
        assertEquals(listOf("/sd/Docs", "/sd/New"), updated.universalPaths())
        assertTrue(updated.universal.first().ticked, "ticks are kept")
        val pending = loaded.remove("/sd/Family").withStoredUniversal(listOf("/sd/Family", "/sd/Docs", "/sd/New"))
        assertEquals(listOf("/sd/Docs"), pending.universalPaths())
        assertTrue(pending.universalChanged)
    }

    @Test
    fun removingASelectedFolderDropsItAndTickingTwiceUnticks() {
        val state = loaded.add(listOf("/sd/Cats", "/sd/Dogs")).remove("/sd/Cats").toggle("/sd/Dogs").toggle("/sd/Dogs")
        assertEquals(listOf("/sd/Dogs"), state.selectedPaths())
        assertTrue(state.selected.single().ticked)
        assertFalse(state.universalChanged)
    }

    @Test
    fun skipGivesNoFolderAndStartExactlyTheTickedOnes() {
        assertTrue(loaded.nothingTicked)
        assertEquals(emptyList(), loaded.sessionPaths(UniversalPlacement.END), "Skip: no universal folder either")
        val chosen = loaded.add(listOf("/sd/Cats", "/sd/Dogs")).toggle("/sd/Dogs").toggle("/sd/Docs")
        assertFalse(chosen.nothingTicked)
        assertEquals(listOf("/sd/Cats", "/sd/Docs"), chosen.sessionPaths(UniversalPlacement.END))
        assertEquals(listOf("/sd/Docs", "/sd/Cats"), chosen.sessionPaths(UniversalPlacement.START))
        assertEquals(emptyList(), FolderStepState().sessionPaths(UniversalPlacement.END))
    }

    @Test
    fun selectAllTicksEveryFolderOfOneListAndUnselectAllClearsIt() {
        val state = loaded.add(listOf("/sd/Cats", "/sd/Dogs")).toggle("/sd/Dogs")
        assertFalse(state.allTicked(universal = true))
        assertFalse(state.allTicked(universal = false))

        val universal = state.tickAll(universal = true, ticked = true)
        assertTrue(universal.allTicked(universal = true))
        assertEquals(listOf(true, false), universal.selected.map { it.ticked }, "the other list is untouched")

        val selected = universal.tickAll(universal = false, ticked = true)
        assertTrue(selected.allTicked(universal = false))
        val cleared = selected.tickAll(universal = false, ticked = false)
        assertTrue(cleared.selected.none { it.ticked })
        assertTrue(cleared.allTicked(universal = true), "the other list is untouched")
        assertFalse(cleared.universalChanged, "ticks are not a change to save")
    }

    @Test
    fun anEmptyListIsNotAllTicked() {
        assertFalse(FolderStepState().allTicked(universal = true))
        assertFalse(FolderStepState().allTicked(universal = false))
    }
}
