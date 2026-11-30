package org.rafee_m.photo.feature.dedup.locations

/** Tags for the predefined search locations: the settings page and the new scan's step, by folder path. */
object SearchLocationsTestTags {
    const val ADD = "dedup_locations_add"

    fun remove(path: String) = "dedup_locations_remove_$path"

    fun handle(path: String) = "dedup_locations_handle_$path"
}
