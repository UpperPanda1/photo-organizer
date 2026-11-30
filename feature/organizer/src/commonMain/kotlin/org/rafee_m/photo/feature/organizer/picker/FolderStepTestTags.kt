package org.rafee_m.photo.feature.organizer.picker

/** Identifiers tests use to find the folder step's rows and their controls, by folder path. */
object FolderStepTestTags {
    fun stepFolder(path: String) = "organizer_step_folder_$path"

    fun stepCheck(path: String) = "organizer_step_check_$path"

    fun stepStar(path: String) = "organizer_step_star_$path"

    fun stepRemove(path: String) = "organizer_step_remove_$path"

    fun stepHandle(path: String) = "organizer_step_handle_$path"

    /** The Select all / Unselect all button on a list's bar: the universal folders' or the selected ones'. */
    fun selectAll(universal: Boolean) = "organizer_step_select_all_${if (universal) "universal" else "selected"}"
}
