package org.rafee_m.photo.feature.organizer.picker

import org.jetbrains.compose.resources.StringResource
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.picker_next
import org.rafee_m.photo.feature.organizer.resources.picker_nothing_selected
import org.rafee_m.photo.feature.organizer.resources.picker_nothing_selected_clean
import org.rafee_m.photo.feature.organizer.resources.picker_nothing_selected_duplicates
import org.rafee_m.photo.feature.organizer.resources.picker_nothing_selected_rename
import org.rafee_m.photo.feature.organizer.resources.picker_nothing_selected_tag
import org.rafee_m.photo.feature.organizer.resources.picker_title
import org.rafee_m.photo.feature.organizer.resources.picker_title_clean
import org.rafee_m.photo.feature.organizer.resources.picker_title_duplicates
import org.rafee_m.photo.feature.organizer.resources.picker_title_rename
import org.rafee_m.photo.feature.organizer.resources.picker_title_tag

/**
 * What the picker is choosing sources for: a session to sort (then its folders), a deduplicator scan, or a batch tool:
 * rename, remove metadata, tags (all but the first: the sources only, handed back to the caller). Changes the title,
 * the hint with nothing ticked, and whether the main button needs a selection: a scan can check its predefined search
 * locations alone.
 */
enum class PickerPurpose(
    internal val title: StringResource,
    internal val nothingSelected: StringResource,
    internal val needsSelection: Boolean,
) {
    SORT(Res.string.picker_title, Res.string.picker_nothing_selected, needsSelection = true),
    FIND_DUPLICATES(
        Res.string.picker_title_duplicates,
        Res.string.picker_nothing_selected_duplicates,
        needsSelection = false,
    ),
    RENAME(Res.string.picker_title_rename, Res.string.picker_nothing_selected_rename, needsSelection = true),
    CLEAN(Res.string.picker_title_clean, Res.string.picker_nothing_selected_clean, needsSelection = true),
    TAG(Res.string.picker_title_tag, Res.string.picker_nothing_selected_tag, needsSelection = true),
    ;

    /**
     * Next everywhere: the folders to sort into, the predefined search locations, the new names, what to remove, the
     * tags.
     */
    internal val mainButton get() = Res.string.picker_next
}
