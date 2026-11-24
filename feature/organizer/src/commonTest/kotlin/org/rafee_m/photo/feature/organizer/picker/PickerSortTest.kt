package org.rafee_m.photo.feature.organizer.picker

import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.session.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals

class PickerSortTest {
    private val entries = listOf(
        FolderEntry("/r/c.jpg", "c.jpg", MediaType.PHOTO, sizeBytes = 5, modifiedMillis = 40),
        FolderEntry("/r/Zoo", "Zoo", type = null, modifiedMillis = 10),
        FolderEntry("/r/b.jpg", "b.jpg", MediaType.PHOTO, sizeBytes = 5, modifiedMillis = 20),
        FolderEntry("/r/apple", "apple", type = null, modifiedMillis = 30),
        FolderEntry("/r/A.mp4", "A.mp4", MediaType.VIDEO, sizeBytes = 50, modifiedMillis = 5),
    )

    private fun names(sort: PickerSort) = sort.sorted(entries).map { it.name }

    @Test
    fun foldersStayOnTopInEveryOrder() {
        PickerSort.entries.forEach { sort ->
            assertEquals(setOf("Zoo", "apple"), names(sort).take(2).toSet(), "$sort")
        }
    }

    @Test
    fun byNameIgnoringCaseEitherWay() {
        assertEquals(listOf("apple", "Zoo", "A.mp4", "b.jpg", "c.jpg"), names(PickerSort.NAME_AZ))
        assertEquals(listOf("Zoo", "apple", "c.jpg", "b.jpg", "A.mp4"), names(PickerSort.NAME_ZA))
    }

    @Test
    fun byDateChangedFoldersAndFilesEachByTheirOwnDate() {
        assertEquals(listOf("apple", "Zoo", "c.jpg", "b.jpg", "A.mp4"), names(PickerSort.MODIFIED_NEWEST))
        assertEquals(listOf("Zoo", "apple", "A.mp4", "b.jpg", "c.jpg"), names(PickerSort.MODIFIED_OLDEST))
    }

    @Test
    fun bySizeFilesOnlyWithFoldersByNameAndEqualSizesByName() {
        assertEquals(listOf("apple", "Zoo", "A.mp4", "b.jpg", "c.jpg"), names(PickerSort.LARGEST))
        assertEquals(listOf("apple", "Zoo", "b.jpg", "c.jpg", "A.mp4"), names(PickerSort.SMALLEST))
    }

    @Test
    fun theListStartsByNameAsTheLibraryListsIt() {
        assertEquals(PickerSort.NAME_AZ, PickerSort.DEFAULT)
    }
}
