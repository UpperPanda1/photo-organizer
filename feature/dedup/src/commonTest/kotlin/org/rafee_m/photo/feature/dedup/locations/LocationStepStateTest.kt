package org.rafee_m.photo.feature.dedup.locations

import org.rafee_m.photo.core.data.FolderProblem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The new scan's step with the predefined search locations: pure rules. */
class LocationStepStateTest {
    private val loaded = LocationStepState().withStored(listOf("/sd/DCIM/Camera", "/sd/WhatsApp"))

    private fun LocationStepState.paths() = locations.map { it.path }

    private fun LocationStepState.ticked() = locations.filter { it.ticked }.map { it.path }

    @Test
    fun theStoredLocationsAreOfferedUntickedWithNothingToSave() {
        assertEquals(listOf("/sd/DCIM/Camera", "/sd/WhatsApp"), loaded.paths())
        assertEquals(emptyList(), loaded.ticked())
        assertFalse(loaded.changed)
        assertTrue(loaded.read)
        assertFalse(LocationStepState().read, "nothing shown as empty before the list is read")
    }

    @Test
    fun addedFoldersJoinTickedAtTheEndAndOneAlreadyOfferedIsTicked() {
        val state = loaded.add(listOf("/sd/Download", "/sd/WhatsApp", "/sd/Download"))
        assertEquals(listOf("/sd/DCIM/Camera", "/sd/WhatsApp", "/sd/Download"), state.paths())
        assertEquals(listOf("/sd/WhatsApp", "/sd/Download"), state.ticked())
        assertTrue(state.changed, "an added folder is offered to Save")
    }

    @Test
    fun removingIsAChangeToSaveTickingIsNot() {
        assertFalse(loaded.toggle("/sd/WhatsApp").changed)
        assertEquals(listOf("/sd/WhatsApp"), loaded.toggle("/sd/WhatsApp").ticked())
        assertEquals(emptyList(), loaded.toggle("/sd/WhatsApp").toggle("/sd/WhatsApp").ticked())
        val removed = loaded.remove("/sd/WhatsApp")
        assertEquals(listOf("/sd/DCIM/Camera"), removed.paths())
        assertTrue(removed.changed)
        assertFalse(removed.saved().changed, "saved: the list shown is the stored one")
    }

    @Test
    fun selectAllTicksEveryLocationAndUnselectAllClearsThem() {
        assertFalse(loaded.allTicked)
        val all = loaded.tickAll(ticked = true)
        assertTrue(all.allTicked)
        assertEquals(loaded.paths(), all.ticked())
        assertEquals(emptyList(), all.tickAll(ticked = false).ticked())
        assertFalse(LocationStepState().withStored(emptyList()).allTicked, "an empty list is not all ticked")
    }

    @Test
    fun aStoredChangeReplacesTheListOnlyWithNothingPendingAndKeepsTicks() {
        val ticked = loaded.toggle("/sd/WhatsApp")
        val updated = ticked.withStored(listOf("/sd/WhatsApp", "/sd/Screenshots"))
        assertEquals(listOf("/sd/WhatsApp", "/sd/Screenshots"), updated.paths())
        assertEquals(listOf("/sd/WhatsApp"), updated.ticked(), "ticks are kept")

        val pending = loaded.remove("/sd/DCIM/Camera").withStored(listOf("/sd/DCIM/Camera", "/sd/WhatsApp", "/sd/New"))
        assertEquals(listOf("/sd/WhatsApp"), pending.paths(), "unsaved changes are not overwritten")
        assertTrue(pending.changed)
    }

    @Test
    fun theScanChecksWhatWasPickedAndTheTickedLocationsEachOnce() {
        val state = loaded.toggle("/sd/WhatsApp").toggle("/sd/DCIM/Camera")
        assertEquals(
            listOf("/sd/Download", "/sd/DCIM/Camera", "/sd/WhatsApp"),
            state.sources(picked = listOf("/sd/Download", "/sd/DCIM/Camera")),
        )
        assertEquals(listOf("/sd/Download"), loaded.sources(picked = listOf("/sd/Download")), "Skip: picked only")
        assertEquals(emptyList(), loaded.sources(picked = emptyList()), "nothing to check")
    }

    @Test
    fun theButtonSaysSkipOnlyWhenSomethingWasPickedAndNoLocationIsTicked() {
        assertEquals(StartButton.SKIP, loaded.startButton(picked = listOf("/sd/Download")))
        assertEquals(StartButton.FIND, loaded.toggle("/sd/WhatsApp").startButton(picked = listOf("/sd/Download")))
        assertEquals(StartButton.FIND, loaded.toggle("/sd/WhatsApp").startButton(picked = emptyList()))
        assertEquals(StartButton.NOTHING, loaded.startButton(picked = emptyList()), "nothing picked, nothing ticked")
    }

    @Test
    fun aScanIsNamedAfterItsFirstFolderAndHowManyMore() {
        assertEquals("Camera", scanName(listOf("/sd/DCIM/Camera")))
        assertEquals("Camera +2", scanName(listOf("/sd/DCIM/Camera", "/sd/WhatsApp", "/sd/Download")))
        assertEquals("IMG_1.jpg", scanName(listOf("/sd/DCIM/IMG_1.jpg")))
    }

    @Test
    fun aMissingFolderIsNeitherTickedNorChecked() {
        val missing = mapOf("/sd/WhatsApp" to FolderProblem.NOT_FOUND)
        val ticked = loaded.toggle("/sd/WhatsApp").withProblems(missing)
        assertEquals(emptyList(), ticked.sources(emptyList()))
        assertEquals(StartButton.NOTHING, ticked.startButton(emptyList()))
        assertEquals(StartButton.SKIP, ticked.startButton(listOf("/sd/Pictures")))
        assertFalse(ticked.changed, "it stays on the stored list until the user takes it off")

        val untouched = loaded.withProblems(missing).toggle("/sd/WhatsApp")
        assertEquals(emptyList(), untouched.ticked(), "it cannot be ticked")
    }

    @Test
    fun selectAllMeansTheFoldersThatAreThere() {
        val state = loaded.withProblems(mapOf("/sd/WhatsApp" to FolderProblem.NO_STORAGE)).tickAll(ticked = true)
        assertEquals(listOf("/sd/DCIM/Camera"), state.ticked())
        assertTrue(state.allTicked, "the bar offers Unselect all")
        assertTrue(state.canTick)
        val none = loaded.withProblems(loaded.paths().associateWith { FolderProblem.NOT_FOUND })
        assertFalse(none.canTick)
        assertFalse(none.allTicked)
    }

    @Test
    fun aFolderBackAgainHasItsTickAgain() {
        val gone = loaded.toggle("/sd/WhatsApp").withProblems(mapOf("/sd/WhatsApp" to FolderProblem.NO_STORAGE))
        assertEquals(listOf("/sd/WhatsApp"), gone.withProblems(emptyMap()).sources(emptyList()))
        val stored = gone.withStored(listOf("/sd/WhatsApp", "/sd/Screenshots"))
        assertEquals(FolderProblem.NO_STORAGE, stored.locations.first().problem, "a change in Settings keeps marks")
    }
}
