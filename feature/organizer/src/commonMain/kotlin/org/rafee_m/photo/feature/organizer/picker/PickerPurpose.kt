package org.rafee_m.photo.feature.organizer.picker

import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.picker_find_duplicates
import org.rafee_m.photo.feature.organizer.resources.picker_next
import org.rafee_m.photo.feature.organizer.resources.picker_title
import org.rafee_m.photo.feature.organizer.resources.picker_title_duplicates

/**
 * What the picker is choosing sources for: a session to sort (then its folders), or a deduplicator scan (the sources
 * only, handed back to the caller). Changes only the title and the main button.
 */
enum class PickerPurpose {
    SORT,
    FIND_DUPLICATES,
    ;

    internal val title get() = if (this == SORT) Res.string.picker_title else Res.string.picker_title_duplicates

    internal val mainButton get() = if (this == SORT) Res.string.picker_next else Res.string.picker_find_duplicates
}
