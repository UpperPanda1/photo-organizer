package org.rafee_m.photo

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.media.ExifInterface
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.AndroidMediaLibrary
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.SortField
import org.rafee_m.photo.core.session.SortOrder
import org.rafee_m.photo.feature.organizer.picker.PickerSort
import org.robolectric.Robolectric
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class AndroidMediaLibraryTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val library = AndroidMediaLibrary(ApplicationProvider.getApplicationContext())

    @Test
    fun listShowsFoldersThenMediaAndHidesEverythingElse() = runBlocking {
        val root = temp.root
        root.resolve("Trips").mkdir()
        root.resolve(".thumbnails").mkdir()
        root.resolve("b.JPG").writeText("12345")
        root.resolve("a.mp4").writeText("1")
        root.resolve("notes.txt").writeText("x")
        root.resolve(".hidden.jpg").writeText("x")
        root.resolve("Trips").setLastModified(1_600_000_000_000)
        root.resolve("b.JPG").setLastModified(1_700_000_000_000)

        val entries = library.list(root.absolutePath)

        assertEquals(listOf("Trips", "a.mp4", "b.JPG"), entries.map { it.name })
        assertEquals(listOf(null, MediaType.VIDEO, MediaType.PHOTO), entries.map { it.type })
        assertEquals(5L, entries[2].sizeBytes)
        // The date changed, for the picker's order: files and folders alike.
        assertEquals(1_700_000_000_000, entries[2].modifiedMillis)
        assertEquals(1_600_000_000_000, entries[0].modifiedMillis)
        assertTrue(library.list(root.resolve("missing").absolutePath).isEmpty())
    }

    /** The picker skips sorting in its default order because the library already lists in it. */
    @Test
    fun listIsAlreadyInThePickersDefaultOrder() = runBlocking {
        val root = temp.root
        listOf("beta", "Alpha", "zeta").forEach { root.resolve(it).mkdir() }
        listOf("b.jpg", "A.JPG", "c.mp4", "a2.png", "Z.heic").forEach { root.resolve(it).writeText("x") }

        val entries = library.list(root.absolutePath)

        assertEquals(PickerSort.DEFAULT.sorted(entries), entries)
        val expected = listOf("Alpha", "beta", "zeta", "A.JPG", "a2.png", "b.jpg", "c.mp4", "Z.heic")
        assertEquals(expected, entries.map { it.name })
    }

    @Test
    fun scanAsksMediaStoreForTheChosenTypesUnderTheSourcesAndMapsRows() = runBlocking {
        val folder = temp.newFolder("DCIM")
        val provider = FakeMediaProvider(
            rows = listOf(
                // path, name, size, modified (s), taken (ms), type — in the library's projection order
                arrayOf("${folder.path}/b.jpg", "b.jpg", 20L, 5L, 9000L, IMAGE),
                arrayOf("${folder.path}/a.jpg", "a.jpg", 10L, 7L, 0L, IMAGE),
                arrayOf("${folder.path}/a.jpg", "a.jpg", 10L, 7L, 0L, IMAGE), // duplicate
                arrayOf(null, "broken", 1L, 1L, 1L, IMAGE),
            ),
        )
        Robolectric.setupContentProvider(FakeMediaProvider::class.java, MediaStore.AUTHORITY).also {
            FakeMediaProvider.instance = provider
        }
        val setup = SessionSetup(
            name = "s",
            sources = listOf(folder.path, "/sd/one.jpg"),
            mediaTypes = setOf(MediaType.PHOTO),
            sort = SortOrder(SortField.DATE_TAKEN, ascending = true),
        )

        val items = library.scan(setup)

        assertEquals(listOf("a.jpg", "b.jpg"), items.map { it.name })
        assertEquals(7000L, items[0].dateTaken) // no date taken: falls back to modified
        assertEquals(9000L, items[1].dateTaken)
        assertEquals(5000L, items[1].dateModified)
        assertEquals(listOf("${folder.path}/%", "/sd/one.jpg"), provider.lastArgs)
        assertTrue(provider.lastSelection!!.startsWith("media_type IN ($IMAGE) AND "))
    }

    /** Rows in the library's projection order; [taken] 0: the index has no date taken. */
    private fun row(file: File, modifiedSeconds: Long, taken: Long, type: Int = IMAGE) =
        arrayOf<Any?>(file.path, file.name, file.length(), modifiedSeconds, taken, type)

    private fun scan(vararg rows: Array<Any?>, order: SortOrder = SortOrder(SortField.DATE_TAKEN, ascending = true)) =
        runBlocking {
            Robolectric.setupContentProvider(FakeMediaProvider::class.java, MediaStore.AUTHORITY)
            FakeMediaProvider.instance = FakeMediaProvider(rows.toList())
            library.scan(SessionSetup("s", listOf(temp.root.path), MediaType.entries.toSet(), order))
        }

    /**
     * Android's index has no date taken for a photo that names no time zone and was copied to the phone more than a day
     * later. It was sorted by the day it was copied: here after both others instead of between them.
     */
    @Test
    fun aPhotoCopiedFromACameraIsSortedByTheDayItWasTaken() {
        val copied = temp.root.resolve("DSC_1.jpg").writeJpegWithExif(TAKEN to "2025:02:20 14:15:03")
        val before = temp.newFile("before.jpg")
        val after = temp.newFile("after.jpg")

        val items = scan(
            row(copied, modifiedSeconds = MARCH, taken = 0),
            row(after, modifiedSeconds = MARCH, taken = COPIED_TAKEN + 1_000),
            row(before, modifiedSeconds = MARCH, taken = COPIED_TAKEN - 1_000),
        )

        assertEquals(listOf("before.jpg", "DSC_1.jpg", "after.jpg"), items.map { it.name })
        assertEquals(COPIED_TAKEN, items[1].dateTaken)
        assertEquals("the date changed stays its own", MARCH * 1_000, items[1].dateModified)
    }

    /** The order can be changed later in the session, so the date is right whatever order it starts in. */
    @Test
    fun theDateIsReadWhateverOrderTheSessionStartsIn() {
        val copied = temp.root.resolve("DSC_1.jpg").writeJpegWithExif(TAKEN to "2025:02:20 14:15:03")
        val items = scan(row(copied, MARCH, taken = 0), order = SortOrder(SortField.NAME))
        assertEquals(COPIED_TAKEN, items.single().dateTaken)
    }

    @Test
    fun aDateTheIndexHasIsKeptAndWhereThereIsNoneTheDateChangedCounts() {
        val dated = temp.root.resolve("a.jpg").writeJpegWithExif(TAKEN to "2025:02:20 14:15:03")
        val zeros = temp.root.resolve("b.jpg").writeJpegWithExif(TAKEN to "0000:00:00 00:00:00")
        val messenger = temp.root.resolve("c.jpg").writeJpegWithExif()
        val gone = temp.root.resolve("d.jpg")
        // A video is not opened: even with a photo's data in it, that is not where a video has its date.
        val video = temp.root.resolve("e.mp4").writeJpegWithExif(TAKEN to "2025:02:20 14:15:03")

        val items = scan(
            row(dated, MARCH, taken = 5_000),
            row(zeros, MARCH, taken = 0),
            row(messenger, MARCH, taken = 0),
            row(gone, MARCH, taken = 0),
            row(video, MARCH, taken = 0, type = MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO),
        )

        val changed = MARCH * 1_000
        assertEquals(
            mapOf("a.jpg" to 5_000L, "b.jpg" to changed, "c.jpg" to changed, "d.jpg" to changed, "e.mp4" to changed),
            items.associate { it.name to it.dateTaken },
        )
    }

    /** Stands in for the system media provider: records the query and returns fixed rows. */
    class FakeMediaProvider(private val rows: List<Array<Any?>> = emptyList()) : ContentProvider() {
        var lastSelection: String? = null
        var lastArgs: List<String>? = null

        override fun onCreate() = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor {
            val target = instance ?: this
            target.lastSelection = selection
            target.lastArgs = selectionArgs?.toList()
            return MatrixCursor(projection).apply { target.rows.forEach { addRow(it) } }
        }

        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

        companion object {
            var instance: FakeMediaProvider? = null
        }
    }

    private companion object {
        const val IMAGE = MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE
        const val TAKEN = ExifInterface.TAG_DATETIME_ORIGINAL

        /** 5 March 2025, in seconds: when the photos were copied. */
        const val MARCH = 1_741_132_800L

        /** 20 February 2025, 14:15:03 by the phone's clock. */
        val COPIED_TAKEN = LocalDateTime.of(2025, 2, 20, 14, 15, 3).atZone(ZoneId.systemDefault()).toInstant()
            .toEpochMilli()
    }
}
