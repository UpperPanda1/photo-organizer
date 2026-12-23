package org.rafee_m.photo

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.AndroidDedupFiles
import org.rafee_m.photo.core.data.DedupScope
import org.rafee_m.photo.core.session.MediaType
import java.io.File
import java.nio.file.Files

/**
 * Folders galleries skip (`.nomedia`, such as WhatsApp's `Sent`) are walked when hidden folders are on. Robolectric
 * has no MediaStore, so only the walk lists anything here.
 */
@RunWith(AndroidJUnit4::class)
class DedupListingTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val files = AndroidDedupFiles(ApplicationProvider.getApplicationContext())

    private fun file(path: String): File = temp.root.resolve(path).apply {
        parentFile!!.mkdirs()
        writeText(path)
    }

    private fun listed(includeHidden: Boolean, types: Set<MediaType> = setOf(MediaType.PHOTO)) = runBlocking {
        files.list(DedupScope(listOf(temp.root.path), types, includeHidden = includeHidden))
            .map { it.path.removePrefix(temp.root.path + "/") }.toSet()
    }

    private fun library() {
        file("WhatsApp/Media/WhatsApp Images/Sent/.nomedia")
        file("WhatsApp/Media/WhatsApp Images/Sent/IMG-1.jpg")
        file("Hidden/.nomedia")
        file("Hidden/Deeper/IMG-2.png") // under a .nomedia further up
        file("Hidden/clip.mp4")
        file("Hidden/.thumbnails/cache.jpg") // a dot-folder: a cache, never a photo of the user's
        file("Android/data/com.app/.nomedia")
        file("Android/data/com.app/inner.jpg") // app-private
        file("Hidden/notes.txt")
    }

    @Test
    fun photosInFoldersGalleriesSkipAreListedWhenHiddenFoldersAreOn() {
        library()
        assertEquals(setOf("WhatsApp/Media/WhatsApp Images/Sent/IMG-1.jpg", "Hidden/Deeper/IMG-2.png"), listed(true))
    }

    /** The user can pick a folder, or a single photo, whose `.nomedia` is in a folder above it. */
    @Test
    fun aPickBelowTheNomediaFolderIsListedToo() = runBlocking {
        library()
        fun picked(source: String, hidden: Boolean = true) = runBlocking {
            files.list(DedupScope(listOf(temp.root.resolve(source).path), setOf(MediaType.PHOTO), hidden))
                .map { it.path.removePrefix(temp.root.path + "/") }
        }
        assertEquals(listOf("Hidden/Deeper/IMG-2.png"), picked("Hidden/Deeper"))
        assertEquals(listOf("Hidden/Deeper/IMG-2.png"), picked("Hidden/Deeper/IMG-2.png"))
        assertEquals("only photos were asked for", emptyList<String>(), picked("Hidden/clip.mp4"))
        assertEquals("hidden folders are off", emptyList<String>(), picked("Hidden/Deeper", hidden = false))
    }

    @Test
    fun theyAreNotListedWhenHiddenFoldersAreOff() {
        library()
        assertEquals(emptySet<String>(), listed(false))
    }

    @Test
    fun aLinkToAFolderAboveDoesNotMakeTheWalkEndless() {
        library()
        val sent = temp.root.resolve("WhatsApp/Media/WhatsApp Images/Sent")
        Files.createSymbolicLink(sent.resolve("loop").toPath(), temp.root.toPath())

        assertEquals(setOf("WhatsApp/Media/WhatsApp Images/Sent/IMG-1.jpg", "Hidden/Deeper/IMG-2.png"), listed(true))
    }

    @Test
    fun missingNamesTheFilesThatAreGone() = runBlocking {
        val here = file("DCIM/a.jpg").path
        val gone = temp.root.resolve("DCIM/b.jpg").path
        assertEquals(listOf(gone), files.missing(listOf(here, gone)))
    }

    @Test
    fun onlyThePickedMediaTypesAreListed() {
        library()
        assertEquals(setOf("Hidden/clip.mp4"), listed(true, setOf(MediaType.VIDEO)))
    }
}
