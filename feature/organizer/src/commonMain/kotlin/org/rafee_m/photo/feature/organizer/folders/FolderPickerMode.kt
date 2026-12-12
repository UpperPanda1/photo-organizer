package org.rafee_m.photo.feature.organizer.folders

import org.jetbrains.compose.resources.StringResource
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folders_picker_none
import org.rafee_m.photo.feature.organizer.resources.folders_picker_none_locations
import org.rafee_m.photo.feature.organizer.resources.folders_picker_nothing_selected
import org.rafee_m.photo.feature.organizer.resources.folders_picker_nothing_selected_locations

/**
 * What folders the picker chooses: places to move photos to (a new folder can be named), or places to look in
 * (another tool's search locations: only folders that exist). Changes only the words and the "New folder" row.
 */
enum class FolderPickerMode {
    TARGETS,
    LOCATIONS,
    ;

    internal val nothingTicked: StringResource
        get() = when (this) {
            TARGETS -> Res.string.folders_picker_nothing_selected
            LOCATIONS -> Res.string.folders_picker_nothing_selected_locations
        }

    internal val noFolders: StringResource
        get() = when (this) {
            TARGETS -> Res.string.folders_picker_none
            LOCATIONS -> Res.string.folders_picker_none_locations
        }
}
