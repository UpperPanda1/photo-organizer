package org.rafee_m.photo.feature.dedup.settings

/** Tags for Settings → Find Duplicates, one per option. */
object DedupSettingsTestTags {
    const val SEARCH_LOCATIONS = "dedup_settings_search_locations"
    const val HIDDEN = "dedup_settings_hidden"
    const val MIN_SIZE = "dedup_settings_min_size"
    const val SIMILAR = "dedup_settings_similar"
    const val EDITED = "dedup_settings_edited"
    const val SCENE = "dedup_settings_scene"
    const val ROTATIONS = "dedup_settings_rotations"
    const val SCREENSHOTS = "dedup_settings_screenshots"
    const val LEVEL = "dedup_settings_level"
    const val SPAN = "dedup_settings_span"
    const val CAMERA_FOLDER = "dedup_settings_camera_folder"
    const val FIRST_RULE = "dedup_settings_first_rule"
    const val SORT_SETS = "dedup_settings_sort_sets"
    const val SORT_IN_SET = "dedup_settings_sort_in_set"
    const val MARK_EXACT = "dedup_settings_mark_exact"
    const val MARK_SUGGESTIONS = "dedup_settings_mark_suggestions"
    const val CLEAR = "dedup_settings_clear"
    const val RESET = "dedup_settings_reset"

    /** The confirm button of the Clear and Reset questions. */
    const val CONFIRM = "dedup_settings_confirm"

    /** An option inside a segmented or list choice: "<setting tag>_<option name>". */
    fun option(setting: String, option: Enum<*>) = "${setting}_${option.name}"
}
