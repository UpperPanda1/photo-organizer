package org.rafee_m.photo.feature.batch

/** Tags for the batch tools' interactive elements. */
object BatchTestTags {
    const val RENAME_TOOL = "batch_rename_tool"
    const val LAST_UNDO = "batch_last_undo"
    const val LAST_CONTINUE = "batch_last_continue"
    const val LAST_LEAVE = "batch_last_leave"
    const val CONFIRM_UNDO = "batch_confirm_undo"
    const val CONFIRM_LEAVE = "batch_confirm_leave"

    const val RUN_STOP = "batch_run_stop"
    const val RUN_CLOSE = "batch_run_close"
    const val RUN_UNDO = "batch_run_undo"
    const val RUN_CONTINUE = "batch_run_continue"

    const val LIST = "rename_list"
    const val HELP = "rename_help"
    const val PATTERN = "rename_pattern"
    const val RECENT = "rename_recent"
    const val ORDER = "rename_order"
    const val TO_CHECK = "rename_to_check"
    const val ADD_REPLACEMENT = "rename_add_replacement"
    const val OPTIONS = "rename_options"
    const val RENAME = "rename_button"
    const val SUMMARY = "rename_summary"
    const val PREVIEW_ROW = "rename_preview_row"

    const val RESTART = "rename_restart"
    const val BY_FOLDER = "rename_by_folder"
    const val EXTENSION = "rename_extension"
    const val NO_DATE = "rename_no_date"

    const val WORD_OK = "rename_word_ok"
    const val WORD_FORMAT = "rename_word_format"
    const val NUMBER_AUTO = "rename_number_auto"
    const val NUMBER_FIRST = "rename_number_first"
    const val NUMBER_STEP = "rename_number_step"
    const val SLICE_FROM = "rename_slice_from"
    const val SLICE_TO = "rename_slice_to"
    const val SLICE_COUNT = "rename_slice_count"

    const val CLEAN_TOOL = "batch_clean_tool"
    const val CLEAN_LIST = "clean_list"
    const val CLEAN_FOLDER = "clean_folder"
    const val CLEAN_NAMES = "clean_names"
    const val CLEAN_KEEP_DATE = "clean_keep_date"
    const val CLEAN_VIDEO = "clean_video"
    const val CLEAN_SUMMARY = "clean_summary"
    const val CLEAN_BUTTON = "clean_button"
    const val CLEAN_CONFIRM = "clean_confirm"
    const val CLEAN_PHOTO = "clean_photo"
    const val CLEAN_STOP = "clean_stop"
    const val CLEAN_CLOSE = "clean_close"
    const val CLEAN_REST = "clean_rest"

    const val TAGS_TOOL = "batch_tags_tool"
    const val TAGS_LIST = "tags_list"
    const val TAGS_FIELD = "tags_field"
    const val TAGS_ADD = "tags_add"
    const val TAGS_SHOW_ALL = "tags_show_all"
    const val TAGS_KEEP_DATE = "tags_keep_date"
    const val TAGS_PHOTO = "tags_photo"
    const val TAGS_SUMMARY = "tags_summary"
    const val TAGS_BUTTON = "tags_button"
    const val TAGS_STOP = "tags_stop"
    const val TAGS_UNDO = "tags_undo"
    const val TAGS_OPEN_UNDO = "tags_open_undo"
    const val TAGS_REST = "tags_rest"
    const val TAGS_CLOSE = "tags_close"

    /** The chip of a tag, as spelled. */
    fun tag(label: String) = "tags_tag_$label"

    /** The chip of a tag used before. */
    fun recentTag(label: String) = "tags_recent_$label"

    /** The switch of one kind of metadata, by its `MetadataKind` name. */
    fun kind(name: String) = "clean_kind_$name"

    /** A starting point, by its `StartPoint` name. */
    fun start(name: String) = "rename_start_$name"

    /** The chip that inserts `{word}`. */
    fun insert(word: String) = "rename_insert_$word"

    /** The row with the options of the [index]-th word of the pattern. */
    fun word(index: Int) = "rename_word_$index"

    fun find(index: Int) = "rename_find_$index"

    fun replaceWith(index: Int) = "rename_replace_with_$index"

    fun removeReplacement(index: Int) = "rename_remove_replacement_$index"

    /** One choice of an option, by its enum name. */
    fun choice(name: String) = "rename_choice_$name"
}
