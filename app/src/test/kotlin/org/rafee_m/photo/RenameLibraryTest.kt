package org.rafee_m.photo

import android.media.ExifInterface
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.PhotoTime
import org.rafee_m.photo.core.batch.RenameBatch
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.data.AndroidRenameLibrary
import org.rafee_m.photo.core.session.MediaType
import org.robolectric.Robolectric
import java.io.File
import java.util.TimeZone

/** What a new name can be made of: from the system's index, the folder, and the photo itself. */
@RunWith(AndroidJUnit4::class)
class RenameLibraryTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val library = AndroidRenameLibrary(ApplicationProvider.getApplicationContext())
    private val zone = TimeZone.getDefault()

    @Before
    fun setUp() = TimeZone.setDefault(TimeZone.getTimeZone("Asia/Dhaka")) // UTC+6

    @After
    fun tearDown() = TimeZone.setDefault(zone)

    /** Path, size, modified (s), taken (ms), width, height, orientation, type, generation: the listing's columns. */
    private fun index(vararg rows: Array<Any?>) {
        Robolectric.setupContentProvider(AndroidMediaLibraryTest.FakeMediaProvider::class.java, MediaStore.AUTHORITY)
        AndroidMediaLibraryTest.FakeMediaProvider.instance = AndroidMediaLibraryTest.FakeMediaProvider(rows.toList())
    }

    private fun jpeg(name: String, vararg tags: Pair<String, String>): RenameFile {
        val file = File(temp.root, name).writeJpegWithExif(*tags)
        return RenameFile(file.path, file.length(), 0)
    }

    private fun read(vararg files: RenameFile) = runBlocking { library.withCameraData(files.toList()) }

    @Test
    fun photosComeFromTheIndexWithWhatItKnows() = runBlocking {
        val dir = temp.newFolder("DCIM").path
        index(
            arrayOf("$dir/a.jpg", 20L, 5L, 9_000L, 4000, 3000, 90, IMAGE, 1L),
            arrayOf("$dir/b.mp4", 30L, 6L, 0L, 0, 0, null, VIDEO, 1L),
        )
        val photos = library.photos(listOf(dir), setOf(MediaType.PHOTO, MediaType.VIDEO))
        assertEquals(
            listOf(
                // As shown: a portrait photo is stored lying on its side.
                RenameFile("$dir/a.jpg", 20, 5_000, takenMillis = 9_000, width = 3000, height = 4000),
                RenameFile("$dir/b.mp4", 30, 6_000),
            ),
            photos,
        )
    }

    /** Hidden files take names too. A folder "Trip" does not get in the way of "Trip.jpg", one called "x.jpg" does. */
    @Test
    fun everyNameInTheFoldersOfThePhotosIsKnown() = runBlocking {
        val dir = temp.newFolder("DCIM")
        listOf("a.jpg", "a.xmp", ".trashed-1-c.jpg").forEach { File(dir, it).writeText("x") }
        listOf("Trip", "x.jpg").forEach { File(dir, it).mkdir() }
        File(dir, "Trip/inside.jpg").writeText("x")
        val names = library.namesAround(listOf(RenameFile("${dir.path}/a.jpg", 1, 0)))
        assertEquals(setOf(dir.path), names.keys)
        assertEquals(setOf("a.jpg", "a.xmp", ".trashed-1-c.jpg", "x.jpg"), names.getValue(dir.path).toSet())
    }

    @Test
    fun theCamerasClockAndNameAreReadFromThePhoto() {
        val photo = jpeg(
            "a.jpg",
            ExifInterface.TAG_DATETIME_ORIGINAL to "2025:02:20 14:15:03",
            ExifInterface.TAG_SUBSEC_TIME_ORIGINAL to "07",
            ExifInterface.TAG_MODEL to " NIKON Z 6 ",
        ).copy(takenMillis = 1_740_000_000_000)

        val read = read(photo).single()

        assertEquals(PhotoTime(2025, 2, 20, 14, 15, 3, millis = 70), read.takenTime)
        assertEquals("NIKON Z 6", read.camera)
        assertEquals("the index knows the instant better", 1_740_000_000_000, read.takenMillis)
    }

    /**
     * Android reports no date taken for a photo without a time zone in it whose file is more than a day younger, such
     * as any copied from a camera (MediaProvider, `parseOptionalDateTaken`). Its order needs the date all the same.
     */
    @Test
    fun aDateTheIndexLeavesOutIsReadFromThePhoto() {
        val read = read(jpeg("a.jpg", ExifInterface.TAG_DATETIME_ORIGINAL to "2025:02:20 14:15:03")).single()
        // 08:15:03 UTC, as the phone's zone is six hours ahead.
        assertEquals(1_740_039_303_000, read.takenMillis)
        assertEquals(PhotoTime(2025, 2, 20, 14, 15, 3), read.takenTime)
    }

    @Test
    fun nothingIsMadeUpWhereAPhotoSaysNothing() {
        val zeros = jpeg("zeros.jpg", ExifInterface.TAG_DATETIME_ORIGINAL to "0000:00:00 00:00:00")
        val never = jpeg("never.jpg", ExifInterface.TAG_DATETIME_ORIGINAL to "2025:02:30 10:00:00")
        val plain = jpeg("plain.jpg")
        val text = File(temp.root, "text.jpg").apply { writeText("no photo") }.let { RenameFile(it.path, 8, 0) }
        val gone = RenameFile("${temp.root}/gone.jpg", 8, 0)
        val files = listOf(zeros, never, plain, text, gone)
        assertEquals(files, read(*files.toTypedArray()))
    }

    /** The index can be behind: a photo deleted or edited by an app that told nobody. */
    @Test
    fun aListIsBroughtUpToWhatIsOnTheStorage() = runBlocking {
        val dir = temp.newFolder("DCIM")
        fun file(name: String, content: String) = File(dir, name).apply {
            writeText(content)
            check(setLastModified(5_000_789))
        }
        val same = RenameFile(file("same.jpg", "abc").path, 3, 5_000_000, takenMillis = 1, camera = "X")
        val edited = RenameFile(file("edited.jpg", "abcdef").path, 3, 5_000_000, takenMillis = 1, camera = "X")
        val gone = RenameFile("${dir.path}/gone.jpg", 3, 5_000_000)

        val now = library.asStored(listOf(gone, edited, same))

        assertEquals(listOf(RenameFile(edited.path, 6, 5_000_789, takenMillis = 1), same), now)
    }

    @Test
    fun thePhonesClockIsUsedWhereThereIsNoOther() {
        assertEquals(PhotoTime(2025, 2, 20, 14, 15, 3, millis = 250), library.phoneTime(1_740_039_303_250))
    }

    /** From the picked folder to the new names. */
    @Test
    fun aFolderIsRenamedByTheCamerasClock() = runBlocking {
        val copied = jpeg("DSC_9.jpg", ExifInterface.TAG_DATETIME_ORIGINAL to "2025:02:20 14:15:03")
        val later = jpeg("DSC_1.jpg", ExifInterface.TAG_DATETIME_ORIGINAL to "2025:02:20 18:00:00")
        index(
            arrayOf(later.path, later.sizeBytes, 5L, 0L, 0, 0, null, IMAGE, 1L),
            arrayOf(copied.path, copied.sizeBytes, 9L, 0L, 0, 0, null, IMAGE, 1L),
        )
        val photos = library.withCameraData(library.photos(listOf(temp.root.path), setOf(MediaType.PHOTO)))
        val plan = RenameBatch(photos, library.namesAround(photos), library::phoneTime)
            .plan(RenameFolder.rule("{date}_{time}_{number}"))
        assertEquals(
            listOf("DSC_9.jpg" to "20250220_141503_1.jpg", "DSC_1.jpg" to "20250220_180000_2.jpg"),
            plan.items.map { it.file.name to it.newName },
        )
        assertNull(plan.items.flatMap { it.notes }.firstOrNull())
    }

    private companion object {
        const val IMAGE = MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE
        const val VIDEO = MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
    }
}
