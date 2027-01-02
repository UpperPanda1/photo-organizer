package org.rafee_m.photo

import android.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.NotTaggable
import org.rafee_m.photo.core.batch.metadata.Piece
import org.rafee_m.photo.core.batch.metadata.Span
import org.rafee_m.photo.core.batch.metadata.TagEdit
import org.rafee_m.photo.core.batch.metadata.TagEditor
import org.rafee_m.photo.core.batch.metadata.TagResult
import org.rafee_m.photo.core.data.BatchTagger
import org.rafee_m.photo.core.data.CleanFailure
import org.rafee_m.photo.core.data.CleanedFile
import org.rafee_m.photo.core.data.TagOutcome
import org.rafee_m.photo.core.data.testMetadataFiles
import org.rafee_m.photo.core.dedup.FileState
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import java.io.File

/** Tags written into real files, and taken back. */
@RunWith(AndroidJUnit4::class)
class TagFilesTest {
    private val batch = BatchFixture()
    private val dir = batch.folder.dir
    private val tagger = BatchTagger(batch.metadata, batch.stores.renames)
    private val beach = TagEdit(listOf("Beach"))

    @After
    fun tearDown() = batch.close()

    private fun tag(vararg files: File, edit: TagEdit = beach, keepDate: Boolean = true): TagOutcome =
        runBlocking { tagger.tag(files.map(batch::listed), edit, keepDate) }

    private fun tagsOf(vararg files: File) =
        runBlocking { batch.metadata.tags(files.map(batch::listed)) }.map { it.tags }

    private fun assertNothingLeftBehind() =
        assertEquals(emptyList<File>(), dir.walk().filter { it.name.endsWith(".part") }.toList())

    @Test
    fun aTagIsWrittenIntoThePhotoAndAllElseStays() {
        val photo = batch.metadataPhotos("a.jpg").single()

        val outcome = tag(photo)

        assertEquals(listOf("a.jpg"), outcome.done.map { it.name })
        assertEquals(listOf(listOf("Beach")), tagsOf(photo))
        val exif = ExifInterface(photo.path)
        assertTrue(exif.getLatLong(FloatArray(2)))
        assertEquals("Test Camera", exif.getAttribute(ExifInterface.TAG_MODEL))
        assertEquals("6", exif.getAttribute(ExifInterface.TAG_ORIENTATION))
        assertEquals(RenameFolder.MODIFIED, photo.lastModified())
        assertEquals(listOf(photo.path), batch.metadata.announced)
        assertNothingLeftBehind()
    }

    @Test
    fun withoutTheOldDateTheFileIsNew() {
        val photo = batch.metadataPhotos("a.jpg").single()
        tag(photo, keepDate = false)
        assertTrue(photo.lastModified() > RenameFolder.MODIFIED)
    }

    /** Undo gives back the very same file, its date too, also when the tags were written without keeping it. */
    @Test
    fun undoMakesEachPhotoWhatItWas() = runBlocking {
        val photos = batch.metadataPhotos("a.jpg", "b.jpg", "c.jpg")
        val before = photos.map { it.readBytes() }
        tag(photos[1])
        val tagged = photos[1].readBytes()

        val outcome = tag(*photos.toTypedArray(), keepDate = false)

        // b.jpg has the tag already: done, never touched, nothing to undo.
        assertEquals(3, outcome.done.size)
        assertEquals(listOf("a.jpg", "c.jpg"), outcome.undo.map { File(it.path).name })
        assertEquals(emptyList<Any>(), tagger.undo(outcome.undo).failed)
        assertArrayEquals(before[0], photos[0].readBytes())
        assertArrayEquals(tagged, photos[1].readBytes())
        assertArrayEquals(before[2], photos[2].readBytes())
        assertEquals(List(3) { RenameFolder.MODIFIED }, photos.map { it.lastModified() })
        assertNothingLeftBehind()
    }

    @Test
    fun aPhotoChangedSinceIsNotTakenBack() = runBlocking {
        val (edited, fine) = batch.metadataPhotos("edited.jpg", "fine.jpg")
        val outcome = tag(edited, fine)
        edited.appendText("another app")
        val failed = tagger.undo(outcome.undo).failed
        assertEquals(listOf(CleanFailure.CHANGED), failed.map { it.second })
        assertTrue(edited.readText().endsWith("another app"))
        assertEquals(listOf(emptyList<String>()), tagsOf(fine))
    }

    /** Another program's change can fit into the spare room of the tags, and keep size and date. */
    @Test
    fun aPhotoChangedSinceWithTheSameSizeAndDateIsNotTakenBack() = runBlocking {
        val photo = batch.metadataPhotos("a.jpg").single()
        val outcome = tag(photo)
        val date = photo.lastModified()
        val edited = photo.readBytes().toString(Charsets.ISO_8859_1).replace("Beach", "Plage")
        photo.writeBytes(edited.toByteArray(Charsets.ISO_8859_1))
        check(photo.setLastModified(date))

        assertEquals(listOf(CleanFailure.CHANGED), tagger.undo(outcome.undo).failed.map { it.second })
        assertEquals(listOf(listOf("Plage")), tagsOf(photo))
        assertNothingLeftBehind()
    }

    @Test
    fun onePhotoThatFailsDoesNotHoldUpTheOthers() {
        val (fine, edited) = batch.metadataPhotos("fine.jpg", "edited.jpg")
        val listed = batch.listed(edited)
        edited.appendText("x")
        val video = File(dir, "video.mp4").apply { writeText("no photo") }
        val damaged = File(dir, "damaged.jpg").apply { writeBytes(fine.readBytes().copyOf(40)) }
        val files = listOf(listed, batch.listed(video), batch.listed(damaged), RenameFile("${dir.path}/gone.jpg", 1, 0))

        val outcome = runBlocking {
            tagger.tag(files + batch.listed(fine), TagEdit(listOf("Beach")), keepDate = true)
        }
        val full = tag(fine, edit = TagEdit(listOf("x".repeat(70_000))))

        assertEquals(
            listOf(CleanFailure.CHANGED, CleanFailure.NOT_SUPPORTED, CleanFailure.DAMAGED, CleanFailure.MISSING),
            outcome.failed.map { it.second },
        )
        assertEquals(listOf("fine.jpg"), outcome.done.map { it.name })
        assertEquals(listOf(CleanFailure.NO_ROOM), full.failed.map { it.second })
        assertEquals(listOf(listOf("Beach")), tagsOf(fine))
        val looks = runBlocking { batch.metadata.tags(files) }
        assertEquals(
            listOf(null, NotTaggable.NOT_SUPPORTED, NotTaggable.DAMAGED, NotTaggable.DAMAGED),
            looks.map { it.problem },
        )
        assertNothingLeftBehind()
    }

    /** Whatever a mistake in the rules would do: what they made is read again before it takes the photo's place. */
    @Test
    fun aFileThatIsNotWhatWasWantedIsThrownAway() {
        val photo = batch.metadataPhotos("a.jpg").single()
        val before = photo.readBytes()
        fun edited(change: (List<Piece>) -> List<Piece>) = testMetadataFiles(tagger = { bytes, edit ->
            val right = TagEditor.edit(bytes, edit) as TagResult.Edited
            TagResult.Edited(right.tags, change(right.pieces), right.untouched)
        })
        val withoutTag = edited { listOf(Piece.Copy(Span(0, photo.length()))) }
        val withoutEnd = edited { pieces ->
            pieces.dropLast(1) + (pieces.last() as Piece.Copy).span.let { Piece.Copy(Span(it.from, it.to - 4)) }
        }
        for (faulty in listOf(withoutTag, withoutEnd)) {
            assertEquals(
                CleanedFile.Failed(CleanFailure.NOT_VERIFIED),
                faulty.tag(batch.listed(photo), TagEdit(listOf("Beach")), keepDate = true),
            )
            assertArrayEquals(before, photo.readBytes())
            assertNothingLeftBehind()
        }
    }

    @Test
    fun aRunThatIsStoppedKeepsWhatIsDone() {
        val photos = batch.metadataPhotos("a.jpg", "b.jpg", "c.jpg")
        var done = 0
        val outcome = runBlocking {
            tagger.tag(photos.map(batch::listed), TagEdit(listOf("Beach")), true, { done = it }) { done < 2 }
        }
        assertEquals(listOf("a.jpg", "b.jpg"), outcome.done.map { it.name })
        assertEquals(listOf(listOf("Beach"), listOf("Beach"), emptyList()), tagsOf(*photos.toTypedArray()))
    }

    /** Apply compares size and date with what the session stored: after tagging, and after the undo. */
    @Test
    fun aDecisionStaysWithATaggedPhoto() = runBlocking {
        val photo = batch.metadataPhotos("a.jpg").single()
        val listed = batch.listed(photo)
        val item = SessionItem(
            0,
            listed.path,
            listed.name,
            listed.sizeBytes,
            0,
            listed.modifiedMillis,
            MediaType.PHOTO,
            Decision.DELETE,
        )
        val session = batch.stores.sessions.create(SessionSetup("s", listOf(dir.path)), listOf(item))
        suspend fun isKnown() = checkNotNull(batch.stores.sessions.load(session)).items.single().let {
            FileState(photo.length(), photo.lastModified()).matches(it.sizeBytes, it.dateModified)
        }

        val outcome = tag(photo)
        assertTrue(photo.length() > listed.sizeBytes)
        assertTrue(isKnown())
        tagger.undo(outcome.undo)
        assertTrue(isKnown())
    }
}
