package org.rafee_m.photo.core.data

import org.rafee_m.photo.core.session.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MediaFilesTest {
    @Test
    fun recognisesPhotosAndVideosByExtensionIgnoringCase() {
        assertEquals(MediaType.PHOTO, mediaTypeOf("IMG_0001.JPG"))
        assertEquals(MediaType.PHOTO, mediaTypeOf("a.b.heic"))
        assertEquals(MediaType.VIDEO, mediaTypeOf("clip.Mp4"))
        assertNull(mediaTypeOf("notes.txt"))
        assertNull(mediaTypeOf("jpg"))
        assertNull(mediaTypeOf("archive.jpg.zip"))
    }

    @Test
    fun selectionMatchesFolderContentsAndExactFilesWithWildcardsEscaped() {
        val selection = pathSelection(folders = listOf("/sd/100%_done/"), files = listOf("/sd/a.jpg"))

        assertEquals("(_data LIKE ? ESCAPE '\\' OR _data = ?)", selection.clause)
        assertEquals(listOf("/sd/100\\%\\_done/%", "/sd/a.jpg"), selection.args)
    }

    @Test
    fun folderSelectionDoesNotMatchSiblingFoldersWithTheSamePrefix() {
        // "/sd/Cats/%" must not match "/sd/Cats2/x.jpg": the trailing slash is part of the pattern.
        assertEquals("/sd/Cats/%", pathSelection(listOf("/sd/Cats"), emptyList()).args.single())
    }

    @Test
    fun foldersComeFirstThenNamesInCaseInsensitiveOrder() {
        val entries = listOf(
            FolderEntry("/b.jpg", "b.jpg", MediaType.PHOTO),
            FolderEntry("/Zoo", "Zoo", null),
            FolderEntry("/A.jpg", "A.jpg", MediaType.PHOTO),
            FolderEntry("/apple", "apple", null),
        )
        assertEquals(listOf("apple", "Zoo", "A.jpg", "b.jpg"), entries.sortedWith(FolderEntryOrder).map { it.name })
    }
}
