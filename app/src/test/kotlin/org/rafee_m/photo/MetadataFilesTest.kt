package org.rafee_m.photo

import android.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.CleanChoice
import org.rafee_m.photo.core.batch.metadata.CleanResult
import org.rafee_m.photo.core.batch.metadata.MetadataCleaner
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.core.batch.metadata.NotCleanable
import org.rafee_m.photo.core.batch.metadata.Piece
import org.rafee_m.photo.core.batch.metadata.Span
import org.rafee_m.photo.core.data.CleanFailure
import org.rafee_m.photo.core.data.CleanJob
import org.rafee_m.photo.core.data.CleanOutcome
import org.rafee_m.photo.core.data.CleanedFile
import org.rafee_m.photo.core.data.RenameOutcome
import org.rafee_m.photo.core.data.testMetadataFiles
import org.rafee_m.photo.core.dedup.FileState
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.SortField
import org.rafee_m.photo.core.session.SortOrder
import java.io.File

/** Removing metadata on real files, read back with Android's own EXIF reader. */
@RunWith(AndroidJUnit4::class)
class MetadataFilesTest {
    private val batch = BatchFixture()
    private val dir = batch.folder.dir

    @After
    fun tearDown() = batch.close()

    private fun photo(name: String = "IMG_1.jpg") = batch.metadataPhotos(name).single()

    private fun clean(
        vararg jobs: CleanJob,
        choice: CleanChoice = CleanChoice.Everything,
        keepDate: Boolean = true,
    ): CleanOutcome = runBlocking { batch.deps.clean.cleaner.clean(jobs.toList(), choice, keepDate) }

    private fun copyOf(file: File, name: String = file.name) =
        CleanJob(batch.listed(file), File(batch.copies, name).path)

    private fun replacing(file: File) = CleanJob(batch.listed(file), copy = null)

    /** Not turned, so that nothing at all is left of its EXIF block. */
    private fun File.upright() = apply {
        ExifInterface(path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, "1")
            saveAttributes()
        }
    }

    private fun hasPlace(file: File) = ExifInterface(file.path).getLatLong(FloatArray(2))

    private fun read(file: File, tag: String): String? = ExifInterface(file.path).getAttribute(tag)

    private fun assertNothingLeftBehind() =
        assertEquals(
            emptyList<String>(),
            (dir.walk() + batch.copies.walk()).map { it.name }.filter { it.endsWith(".part") }.toList(),
        )

    @Test
    fun aCopyIsCleanAndTheOriginalAsItWas() {
        val original = photo()
        val before = original.readBytes()
        assertTrue(hasPlace(original))

        val outcome = clean(copyOf(original, "Photo 1.jpg"))

        val copy = File(batch.copies, "Photo 1.jpg")
        assertEquals(CleanOutcome(listOf(copyOf(original, "Photo 1.jpg")), emptyList()), outcome)
        assertFalse(hasPlace(copy))
        assertEquals(null, read(copy, ExifInterface.TAG_DATETIME_ORIGINAL))
        assertEquals(null, read(copy, ExifInterface.TAG_MODEL))
        assertEquals("6", read(copy, ExifInterface.TAG_ORIENTATION))
        assertEquals(RenameFolder.MODIFIED, copy.lastModified())
        assertArrayEquals(before, original.readBytes())
        assertEquals(listOf(copy.path), batch.metadata.announced)
        assertNothingLeftBehind()
    }

    @Test
    fun anOriginalIsReplacedAndLosesOnlyWhatWasChosen() {
        val original = photo()
        assertEquals(1, clean(replacing(original), choice = CleanChoice.LocationOnly).done.size)
        assertFalse(hasPlace(original))
        assertEquals("2025:02:20 14:15:03", read(original, ExifInterface.TAG_DATETIME_ORIGINAL))
        assertEquals("Test Camera", read(original, ExifInterface.TAG_MODEL))
        assertEquals("6", read(original, ExifInterface.TAG_ORIENTATION))
        assertEquals(RenameFolder.MODIFIED, original.lastModified())
        assertEquals(listOf("IMG_1.jpg"), dir.list()!!.toList())
    }

    @Test
    fun withoutTheOldDateTheFileIsNew() {
        val original = photo()
        clean(replacing(original), keepDate = false)
        assertTrue(original.lastModified() > RenameFolder.MODIFIED)
    }

    @Test
    fun aPhotoWithNothingToRemoveIsCopiedAsItIsAndNeverRewritten() {
        clean(copyOf(batch.metadataPhotos("a.jpg").single().upright()))
        val plain = File(batch.copies, "a.jpg").copyTo(File(dir, "plain.jpg"))
        val before = plain.readBytes()
        val stamp = plain.lastModified()
        assertEquals(
            CleanedFile.Done(plain.path, now = null),
            batch.metadata.clean(replacing(plain), CleanChoice.Everything, true),
        )
        assertEquals(stamp, plain.lastModified())
        clean(copyOf(plain))
        assertArrayEquals(before, File(batch.copies, "plain.jpg").readBytes())
    }

    /** Each photo stands for itself: the others go on, and the failed ones are whole. */
    @Test
    fun onePhotoThatFailsDoesNotHoldUpTheOthers() {
        val (edited, gone, fine) = batch.metadataPhotos("edited.jpg", "gone.jpg", "fine.jpg", "taken.jpg")
        val taken = File(dir, "taken.jpg")
        val damaged = File(dir, "damaged.jpg").apply { writeBytes(fine.readBytes().copyOf(40)) }
        val video = File(dir, "video.mp4").apply { writeText("no photo") }
        val jobs = listOf(edited, gone, damaged, video, taken, fine).map { copyOf(it) }
        edited.appendBytes(byteArrayOf(1))
        check(gone.delete())
        batch.copies.mkdirs()
        File(batch.copies, "taken.jpg").writeText("somebody else's")

        val outcome = clean(*jobs.toTypedArray())

        assertEquals(
            listOf(
                CleanFailure.CHANGED,
                CleanFailure.MISSING,
                CleanFailure.DAMAGED,
                CleanFailure.NOT_SUPPORTED,
                CleanFailure.NAME_TAKEN,
            ),
            outcome.failed.map { it.second },
        )
        assertEquals(listOf("fine.jpg"), outcome.done.map { it.file.name })
        assertEquals("somebody else's", File(batch.copies, "taken.jpg").readText())
        assertEquals(setOf("taken.jpg", "fine.jpg"), batch.copies.list()!!.toSet())
        assertNothingLeftBehind()
    }

    /** Whatever a mistake in the cleaner would do: what it made is read again before it takes the original's place. */
    @Test
    fun aCleanedFileThatIsNotCleanOrHasAnotherPictureIsThrownAway() {
        val original = photo()
        val before = original.readBytes()
        val leavesThePlace = testMetadataFiles { photo, choice ->
            val right = MetadataCleaner.clean(photo, choice) as CleanResult.Cleaned
            CleanResult.Cleaned(right.found, listOf(Piece.Copy(Span(0, photo.size))), right.picture)
        }
        val damagesThePicture = testMetadataFiles { photo, choice ->
            val right = MetadataCleaner.clean(photo, choice) as CleanResult.Cleaned
            val whole = right.pieces.flatMap { piece ->
                when (piece) {
                    is Piece.Copy -> photo.read(piece.span.from, piece.span.length.toInt()).toList()
                    is Piece.Bytes -> piece.bytes.toList()
                    is Piece.Zeros -> List(piece.count.toInt()) { 0 }
                }
            }.toByteArray()
            whole[whole.size - PICTURE_BYTE_FROM_END] = 0x55
            CleanResult.Cleaned(right.found, listOf(Piece.Bytes(whole)), right.picture)
        }
        for (faulty in listOf(leavesThePlace, damagesThePicture)) {
            val result = faulty.clean(replacing(original), CleanChoice.Everything, keepDate = true)
            assertEquals(CleanedFile.Failed(CleanFailure.NOT_VERIFIED), result)
            assertArrayEquals(before, original.readBytes())
            assertNothingLeftBehind()
        }
    }

    /** Another app can write to a photo while it is being cleaned: its work must not be replaced. */
    @Test
    fun aPhotoEditedWhileItIsCleanedIsLeftAlone() {
        val original = photo()
        val edited = testMetadataFiles { photo, choice ->
            MetadataCleaner.clean(photo, choice).also { original.appendText("edited meanwhile") }
        }
        val result = edited.clean(replacing(original), CleanChoice.Everything, keepDate = true)
        assertEquals(CleanedFile.Failed(CleanFailure.CHANGED), result)
        assertTrue(original.readText().endsWith("edited meanwhile"))
        assertNothingLeftBehind()
    }

    /** The system's decoder throws at this one instead of saying that it cannot read it. */
    @Test
    fun aPhotoTheSystemStumblesOverFailsAlone() {
        val fine = photo("fine.jpg")
        val header = intArrayOf(0xFF, 0xD8, 0xFF, 0xFE, 0, 6, 1, 2, 3, 4, 0xFF, 0xDA, 0, 2, 0xFF, 0xD9)
        val odd = File(dir, "odd.jpg").apply { writeBytes(header.map { it.toByte() }.toByteArray()) }
        val before = odd.readBytes()
        val outcome = clean(replacing(odd), replacing(fine))
        assertEquals(listOf(CleanFailure.NOT_VERIFIED), outcome.failed.map { it.second })
        assertEquals(listOf("fine.jpg"), outcome.done.map { it.file.name })
        assertArrayEquals(before, odd.readBytes())
        assertNothingLeftBehind()
    }

    @Test
    fun aPhotoOnACardThatIsOutFailsAsSuch() {
        val onCard = RenameFile("/storage/0000-TEST/DCIM/a.jpg", 1, 0)
        assertEquals(CleanFailure.NO_STORAGE, clean(CleanJob(onCard, copy = null)).failed.single().second)
        val toCard = CleanJob(batch.listed(photo()), "/storage/0000-TEST/Cleaned/a.jpg")
        assertEquals(CleanFailure.NO_STORAGE, clean(toCard).failed.single().second)
    }

    @Test
    fun aRunThatIsStoppedKeepsWhatIsDone() {
        val photos = batch.metadataPhotos("a.jpg", "b.jpg", "c.jpg")
        var cleaned = 0
        val outcome = runBlocking {
            batch.deps.clean.cleaner.clean(photos.map(::replacing), CleanChoice.Everything, true, { cleaned = it }) {
                cleaned < 2
            }
        }
        assertEquals(listOf("a.jpg", "b.jpg"), outcome.done.map { it.file.name })
        assertEquals(listOf(false, false, true), photos.map(::hasPlace))
        assertEquals(photos.take(2).map { it.path }, batch.metadata.announced)
    }

    /** Apply compares size and date with what the session stored: the cleaned photo is still the one decided on. */
    @Test
    fun aDecisionStaysWithAReplacedOriginal() = runBlocking {
        val original = photo()
        val listed = batch.listed(original)
        val item =
            SessionItem(
                0,
                listed.path,
                listed.name,
                listed.sizeBytes,
                0,
                listed.modifiedMillis,
                MediaType.PHOTO,
                Decision.DELETE,
                null,
            )
        val other = item.copy(path = "${dir.path}/other.jpg")
        val setup = SessionSetup("s", listOf(dir.path), MediaType.entries.toSet(), SortOrder(SortField.NAME, true), 0)
        val id = batch.stores.sessions.create(setup, listOf(item, other))

        clean(replacing(original))

        val (stored, untouched) = checkNotNull(batch.stores.sessions.load(id)).items
        assertTrue(FileState(original.length(), original.lastModified()).matches(stored.sizeBytes, stored.dateModified))
        assertTrue(stored.sizeBytes < listed.sizeBytes)
        assertEquals(listed.sizeBytes, untouched.sizeBytes)
    }

    @Test
    fun aRenameCanStillBeUndoneAfterItsPhotosWereCleaned() = runBlocking {
        val photo = photo("a.jpg")
        val made = batch.folder.batch("a.jpg")
        batch.renamer.start(made, made.plan(RenameFolder.rule("Trip")))
        clean(replacing(File(dir, "Trip.jpg")))

        assertEquals(RenameOutcome.Finished(emptyList()), batch.renamer.undo())

        assertTrue(photo.exists())
        assertFalse(hasPlace(photo))
    }

    @Test
    fun aLookTellsWhatEachPhotoHolds() = runBlocking {
        val photo = photo()
        val video = File(dir, "video.mp4").apply { writeText("no photo") }
        val gone = RenameFile("${dir.path}/gone.jpg", 1, 0)
        val (found, unsupported, missing) = batch.metadata.look(listOf(batch.listed(photo), batch.listed(video), gone))
        assertTrue(
            found.found.kinds.containsAll(
                setOf(MetadataKind.LOCATION, MetadataKind.DATE, MetadataKind.CAMERA, MetadataKind.PEOPLE)
            )
        )
        assertEquals(NotCleanable.NOT_SUPPORTED, unsupported.problem)
        assertEquals(NotCleanable.DAMAGED, missing.problem)
    }

    private companion object {
        /** In the compressed picture, before its end mark. */
        const val PICTURE_BYTE_FROM_END = 3
    }
}
