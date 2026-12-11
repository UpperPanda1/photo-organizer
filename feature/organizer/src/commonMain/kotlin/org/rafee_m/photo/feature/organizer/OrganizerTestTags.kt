package org.rafee_m.photo.feature.organizer

/** Identifiers tests use to find the organizer's interactive elements. */
object OrganizerTestTags {
    const val NEW_SESSION_BUTTON = "organizer_new_session"
    const val SESSION_CARD = "organizer_session_card"
    const val SESSION_MENU = "organizer_session_menu"
    const val GRANT_ACCESS_BUTTON = "organizer_grant_access"
    const val PICKER_ROW = "organizer_picker_row"
    const val PICKER_CHECKBOX = "organizer_picker_checkbox"
    const val PICKER_THUMBNAIL = "organizer_picker_thumbnail"
    const val PICKER_LIST = "organizer_picker_list"
    const val SORT_BUTTON = "organizer_sort_button"
    const val START_BUTTON = "organizer_start"
    const val NEXT_BUTTON = "organizer_next"
    const val FOLDER_STEP_SAVE = "organizer_folder_step_save"
    const val FOLDER_STEP_SORT = "organizer_folder_step_sort"
    const val FOLDER_STEP_UNIVERSAL = "organizer_folder_step_universal"
    const val FOLDER_STEP_SELECTED = "organizer_folder_step_selected"
    const val PICKER_ADD_FOLDER = "organizer_picker_add_folder"
    const val CONFIRM_REMOVE_FOLDER = "organizer_confirm_remove_folder"
    const val SWIPE_CARD = "organizer_swipe_card"
    const val SWIPE_FINISHED = "organizer_swipe_finished"
    const val CARD_OPEN_ELSEWHERE = "organizer_card_open_elsewhere"
    const val CARD_FULL_SCREEN = "organizer_card_full_screen"

    /** The folder list a long press on the card opens, and its "Add folders" row when the session has none. */
    const val CARD_FOLDER_MENU = "organizer_card_folder_menu"
    const val CARD_FOLDER_ADD = "organizer_card_folder_add"
    const val FULL_SCREEN_VIEWER = "organizer_full_screen_viewer"
    const val FULL_SCREEN_CLOSE = "organizer_full_screen_close"
    const val KEEP_BUTTON = "organizer_keep"
    const val DELETE_BUTTON = "organizer_delete"
    const val SKIP_BUTTON = "organizer_skip"
    const val UNDO_BUTTON = "organizer_undo"
    const val REVIEW_BUTTON = "organizer_review"
    const val TRAY_HANDLE = "organizer_tray_handle"
    const val TRAY_STYLE = "organizer_tray_style"
    const val ADD_FOLDER = "organizer_add_folder"
    const val FOLDER_PICKER_ROW = "organizer_folder_picker_row"
    const val FOLDER_PICKER_CHECKBOX = "organizer_folder_picker_checkbox"
    const val FOLDER_PICKER_NEW = "organizer_folder_picker_new"
    const val FOLDER_PICKER_NEW_NAME = "organizer_folder_picker_new_name"
    const val FOLDER_PICKER_CREATE = "organizer_folder_picker_create"
    const val FOLDER_PICKER_DONE = "organizer_folder_picker_done"
    const val STRIP_HANDLE = "organizer_strip_handle"
    const val SWIPE_SORT = "organizer_swipe_sort"
    const val VIDEO_PLAY = "organizer_video_play"
    const val VIDEO_SEEK = "organizer_video_seek"
    const val VIDEO_MUTE = "organizer_video_mute"
    const val VIDEO_FULL_SCREEN_BUTTON = "organizer_video_full_screen_button"
    const val VIDEO_FULL_SCREEN = "organizer_video_full_screen"
    const val SWIPE_SETTINGS = "organizer_swipe_settings"
    const val SESSIONS_SETTINGS = "organizer_sessions_settings"

    /** Drag hint icons on the top card, by the swipe direction they belong to. */
    const val HINT_RIGHT = "organizer_hint_right"
    const val HINT_LEFT = "organizer_hint_left"
    const val HINT_UP = "organizer_hint_up"
    const val HINT_DOWN = "organizer_hint_down"
    const val HINT_MOVED = "organizer_hint_moved"

    const val APPLY_BUTTON = "organizer_apply"
    const val REVIEW_RESTART = "organizer_review_restart"
    const val CONFIRM_RESTART = "organizer_confirm_restart"
    const val BATCH_KEEP = "organizer_batch_keep"
    const val BATCH_DELETE = "organizer_batch_delete"
    const val BATCH_MOVE = "organizer_batch_move"
    const val BATCH_UNDECIDED = "organizer_batch_undecided"
    const val CONFIRM_APPLY = "organizer_confirm_apply"
    const val CLOSE_RESULT = "organizer_close_result"

    fun stripItem(index: Int) = "organizer_strip_$index"

    fun stripNumber(index: Int) = "organizer_strip_number_$index"

    fun reviewItem(index: Int) = "organizer_review_item_$index"

    fun reviewSection(key: String) = "organizer_review_section_$key"

    fun reviewSort(key: String) = "organizer_review_sort_$key"

    fun reviewSelectAll(key: String) = "organizer_review_select_all_$key"

    fun folderTile(id: Long) = "organizer_folder_$id"

    /** A folder's row in the card's long-press folder list. */
    fun cardFolder(id: Long) = "organizer_card_folder_$id"

    /** The close button a long-pressed folder tile shows. */
    fun folderRemove(id: Long) = "organizer_folder_remove_$id"

    /** The star that marks a universal folder (picker row or tray tile). */
    fun universalStar(id: Long) = "organizer_universal_$id"
}
