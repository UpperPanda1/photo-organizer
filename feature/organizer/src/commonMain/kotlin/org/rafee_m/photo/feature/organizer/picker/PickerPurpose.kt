package org.rafee_m.photo.feature.organizer.picker

import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.picker_next
import org.rafee_m.photo.feature.organizer.resources.picker_nothing_selected
import org.rafee_m.photo.feature.organizer.resources.picker_nothing_selected_duplicates
import org.rafee_m.photo.feature.organizer.resources.picker_title
import org.rafee_m.photo.feature.organizer.resources.picker_title_duplicates

/**
 * What the picker is choosing sources for: a session to sort (then its folders), or a deduplicator scan (the sources
 * only, handed back to the caller, which then offers its predefined search locations: nothing needs ticking).
 * Changes the title, the hint with nothing ticked, and whether the main button needs a selection.
 */
enum class PickerPurpose {
    SORT,
    FIND_DUPLICATES,
    ;

    internal val title get() = if (this == SORT) Res.string.picker_title else Res.string.picker_title_duplicates

    /** Next in both: sorting goes on to the folders, finding duplicates to the predefined search locations. */
    internal val mainButton get() = Res.string.picker_next

    /** With nothing ticked: a session to sort needs something; a scan can check predefined locations alone. */
    internal val nothingSelected
        get() = if (this == SORT) Res.string.picker_nothing_selected else Res.string.picker_nothing_selected_duplicates

    /** Whether the main button needs something ticked. */
    internal val needsSelection get() = this == SORT
}
