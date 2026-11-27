package org.rafee_m.photo

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FailureReason
import org.rafee_m.photo.core.data.FileResult
import org.rafee_m.photo.core.data.numberedName
import org.rafee_m.photo.core.data.testFileOperations
import java.io.File
import java.nio.file.Files

/** Deleting and moving real files in a temporary folder, including repeats after an interruption. */
@RunWith(AndroidJUnit4::class)
class FileOperationsTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val ops = testFileOperations(allowRename = true)
    private val copyingOps = testFileOperations(allowRename = false)

    private fun file(path: String, content: String) = File(temp.root, path).apply {
        parentFile!!.mkdirs()
        writeText(content)
    }

    private fun folder(path: String) = File(temp.root, path).path

    @Test
    fun deleteRemovesTheFileAndTreatsAMissingOneAsDone() = runBlocking {
        val photo = file("a.jpg", "x")
        assertEquals(FileResult.Done(), ops.delete(photo.path))
        assertFalse(photo.exists())
        assertEquals(FileResult.Done(), ops.delete(photo.path))
    }

    @Test
    fun moveCreatesTheFolderAndRenames() = runBlocking {
        val photo = file("DCIM/a.jpg", "photo")
        val result = ops.move(photo.path, folder("Cats/New"))
        assertEquals(FileResult.Done(folder("Cats/New/a.jpg")), result)
        assertFalse(photo.exists())
        assertEquals("photo", File(folder("Cats/New/a.jpg")).readText())
    }

    @Test
    fun aDifferentFileWithTheSameNameIsKeptAndTheMovedOneNumbered() = runBlocking {
        file("Cats/a.jpg", "other")
        file("Cats/a (1).jpg", "another")
        val photo = file("DCIM/a.jpg", "photo")

        val result = ops.move(photo.path, folder("Cats"))

        assertEquals(FileResult.Done(folder("Cats/a (2).jpg")), result)
        assertEquals("other", File(folder("Cats/a.jpg")).readText())
        assertEquals("photo", File(folder("Cats/a (2).jpg")).readText())
    }

    @Test
    fun anIdenticalFileAlreadyThereMeansOnlyTheOriginalIsRemoved() = runBlocking {
        file("Cats/a.jpg", "photo")
        val photo = file("DCIM/a.jpg", "photo")

        assertEquals(FileResult.Done(folder("Cats/a.jpg")), ops.move(photo.path, folder("Cats")))
        assertFalse(photo.exists())
        assertEquals(listOf("a.jpg"), File(folder("Cats")).list()!!.toList())
    }

    /**
     * The target folder can already hold the very same file under another spelling of its path: Android's shared
     * storage ignores letter case, so MediaStore's `.../dcim/a.jpg` and the picked folder `.../DCIM` are one folder
     * that `canonicalPath` does not recognise. Comparing contents then compares the file with itself, and deleting the
     * "original" deleted the only copy. A link in the target folder reaches the file the same way here.
     */
    @Test
    fun theSameFileReachedByAnotherPathIsNeverDeleted() = runBlocking {
        val photo = file("dcim/a.jpg", "photo")
        val target = File(temp.root, "DCIM").apply { mkdirs() }
        Files.createSymbolicLink(File(target, "a.jpg").toPath(), photo.toPath())

        assertEquals(FileResult.Done(folder("DCIM/a.jpg")), ops.move(photo.path, target.path))

        assertEquals("photo", photo.readText())
    }

    @Test
    fun repeatingAnInterruptedMoveFindsTheFileInPlace() = runBlocking {
        val photo = file("DCIM/a.jpg", "photo")
        ops.move(photo.path, folder("Cats"))

        assertEquals(FileResult.Done(folder("Cats/a.jpg")), ops.move(photo.path, folder("Cats")))
        val gone = file("x.jpg", "1").apply { delete() }
        assertEquals(FileResult.Failed(FailureReason.MISSING), ops.move(gone.path, folder("Cats")))
    }

    @Test
    fun acrossVolumesTheCopyIsVerifiedBeforeTheOriginalGoes() = runBlocking {
        val content = "photo".repeat(50_000) // larger than one copy buffer
        val photo = file("DCIM/big.jpg", content)

        val result = copyingOps.move(photo.path, folder("Card/Cats"))

        assertEquals(FileResult.Done(folder("Card/Cats/big.jpg")), result)
        assertFalse(photo.exists())
        assertEquals(content, File(folder("Card/Cats/big.jpg")).readText())
        assertTrue("no temporary file left behind", File(folder("Card/Cats")).list()!!.none { it.endsWith(".part") })
    }

    @Test
    fun movingIntoTheFolderItIsAlreadyInChangesNothing() = runBlocking {
        val photo = file("Cats/a.jpg", "photo")
        assertEquals(FileResult.Done(photo.path), ops.move(photo.path, folder("Cats")))
        assertTrue(photo.exists())
    }

    @Test
    fun numberedNamesKeepTheExtension() {
        assertEquals("a (1).jpg", numberedName("a.jpg", 1))
        assertEquals("a (2)", numberedName("a", 2))
        assertEquals(".hidden (1)", numberedName(".hidden", 1))
        assertEquals("x.tar (3).gz", numberedName("x.tar.gz", 3))
    }
}
