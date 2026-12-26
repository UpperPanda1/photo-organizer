package org.rafee_m.photo

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.rafee_m.photo.core.data.AndroidFolderCheck
import org.rafee_m.photo.core.data.FolderProblem

/** Whether saved folders are still there, on real files. */
class FolderCheckTest {
    @get:Rule
    val storage = TemporaryFolder()

    private fun problems(vararg paths: String, access: Boolean = true) =
        runBlocking { AndroidFolderCheck { access }.problems(paths.toList()) }

    @Test
    fun aFolderThatIsThereHasNoProblemAndOneThatWentIsNotFound() {
        val there = storage.newFolder("Camera")
        val renamed = storage.newFolder("Trips")
        renamed.renameTo(storage.root.resolve("Trips 2025"))
        val nowAFile = storage.newFile("Cats")
        assertEquals(
            mapOf(renamed.path to FolderProblem.NOT_FOUND, nowAFile.path to FolderProblem.NOT_FOUND),
            problems(there.path, renamed.path, nowAFile.path),
        )
    }

    /** The folder is not gone, its card is: the user should not take it off the list for that. */
    @Test
    fun aFolderOnACardTakenOutIsNotCalledMissing() =
        assertEquals(mapOf(CARD to FolderProblem.NO_STORAGE), problems(CARD))

    /** Without access every folder looks missing (Android 8 to 10): better no word than a wrong one. */
    @Test
    fun withoutStorageAccessNothingIsSaid() =
        assertEquals(emptyMap<String, FolderProblem>(), problems("/none/Cats", CARD, access = false))

    private companion object {
        const val CARD = "/storage/1A2B-3C4D/DCIM"
    }
}
