package org.rafee_m.photo.feature.organizer.folders

import org.jetbrains.compose.resources.StringResource
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folders_picker_none
import org.rafee_m.photo.feature.organizer.resources.folders_picker_none_locations
import org.rafee_m.photo.feature.organizer.resources.folders_picker_nothing_selected
import org.rafee_m.photo.feature.organizer.resources.folders_picker_nothing_selected_copies
import org.rafee_m.photo.feature.organizer.resources.folders_picker_nothing_selected_locations
import org.rafee_m.photo.feature.organizer.resources.folders_picker_use
import org.rafee_m.photo.feature.organizer.resources.picker_add_folder

/**
 * What folders the picker chooses: places to move photos to (a new folder can be named), places to look in (another
 * tool's search locations: only folders that exist), or the one place another tool puts copies.
 */
enum class FolderPickerMode {
    TARGETS,
    LOCATIONS,
    COPIES,
    ;

    /** Ticking a folder unticks the one before. */
    internal val isSingle: Boolean get() = this == COPIES

    /** A new, empty folder is a place to put photos, never one to look in. */
    internal val canCreate: Boolean get() = this != LOCATIONS

    internal val done: StringResource
        get() = if (this == COPIES) Res.string.folders_picker_use else Res.string.picker_add_folder

    internal val nothingTicked: StringResource
        get() = when (this) {
            TARGETS -> Res.string.folders_picker_nothing_selected
            LOCATIONS -> Res.string.folders_picker_nothing_selected_locations
            COPIES -> Res.string.folders_picker_nothing_selected_copies
        }

    internal val noFolders: StringResource
        get() = when (this) {
            TARGETS, COPIES -> Res.string.folders_picker_none
            LOCATIONS -> Res.string.folders_picker_none_locations
        }
}
