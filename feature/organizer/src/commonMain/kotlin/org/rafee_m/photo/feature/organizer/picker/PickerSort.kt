package org.rafee_m.photo.feature.organizer.picker

import org.jetbrains.compose.resources.StringResource
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.sort_largest
import org.rafee_m.photo.feature.organizer.resources.sort_modified_newest
import org.rafee_m.photo.feature.organizer.resources.sort_modified_oldest
import org.rafee_m.photo.feature.organizer.resources.sort_name_az
import org.rafee_m.photo.feature.organizer.resources.sort_name_za
import org.rafee_m.photo.feature.organizer.resources.sort_smallest

/** Case-insensitive by name; the order `MediaLibrary.list` returns within folders and within files. */
private val ByName: Comparator<FolderEntry> = compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
private val NewestFirst: Comparator<FolderEntry> = compareByDescending<FolderEntry> { it.modifiedMillis }.then(ByName)
private val LargestFirst: Comparator<FolderEntry> = compareByDescending<FolderEntry> { it.sizeBytes }.then(ByName)

/**
 * The order of the picker's list of one folder, in menu order. Only the list: a new session starts in the order set in
 * Settings (`SwiperConfig.defaultSort`) and is re-sorted on the swipe screen. Folders always come first; folders have
 * no size, so the size orders list them by name; equal values are by name.
 */
enum class PickerSort(val label: StringResource, order: Comparator<FolderEntry>) {
    NAME_AZ(Res.string.sort_name_az, ByName),
    NAME_ZA(Res.string.sort_name_za, ByName.reversed()),
    MODIFIED_NEWEST(Res.string.sort_modified_newest, NewestFirst),
    MODIFIED_OLDEST(Res.string.sort_modified_oldest, compareBy<FolderEntry> { it.modifiedMillis }.then(ByName)),
    LARGEST(Res.string.sort_largest, LargestFirst),
    SMALLEST(Res.string.sort_smallest, compareBy<FolderEntry> { it.sizeBytes }.then(ByName)),
    ;

    private val comparator = compareBy<FolderEntry> { !it.isFolder }.then(order)

    /** [entries] in this order. O(n log n). */
    fun sorted(entries: List<FolderEntry>): List<FolderEntry> = entries.sortedWith(comparator)

    companion object {
        /** Each time the picker opens; the order `MediaLibrary.list` already returns, so it needs no sorting. */
        val DEFAULT = NAME_AZ
    }
}
