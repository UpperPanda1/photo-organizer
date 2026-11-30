package org.rafee_m.photo.feature.dedup.locations

/** Tags for the predefined search locations: the settings page and the new scan's step, by folder path. */
object SearchLocationsTestTags {
    const val ADD = "dedup_locations_add"

    /** The new scan's step: Save (top bar), Select all / Unselect all (the list's bar), the bottom button. */
    const val SAVE = "dedup_locations_save"
    const val SELECT_ALL = "dedup_locations_select_all"
    const val START = "dedup_locations_start"

    /** The new scan's step: a location's row (the whole row ticks it) and its checkbox. */
    fun row(path: String) = "dedup_locations_row_$path"

    fun check(path: String) = "dedup_locations_check_$path"

    fun remove(path: String) = "dedup_locations_remove_$path"

    fun handle(path: String) = "dedup_locations_handle_$path"
}
