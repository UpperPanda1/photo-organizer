package org.rafee_m.photo

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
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
    }
}
