package org.rafee_m.photo.feature.dedup

import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.dedup.SimilarityLevel

/** Tags for the Find Duplicates screens' interactive elements. */
object DedupTestTags {
    const val SESSIONS_SETTINGS = "dedup_sessions_settings"
    const val NEW_SCAN = "dedup_new_scan"
    const val SESSION_CARD = "dedup_session_card"
    const val SESSION_MENU = "dedup_session_menu"
    const val RESULTS_SETTINGS = "dedup_results_settings"
    const val RESCAN = "dedup_rescan"
    const val STOP = "dedup_stop"
    const val CONTINUE = "dedup_continue"
    const val RETRY = "dedup_retry"
    const val SCAN_PROGRESS = "dedup_scan_progress"
    const val FILTER_ALL = "dedup_filter_all"
    const val MARK_ALL = "dedup_mark_all"
    const val BAR_SUMMARY = "dedup_bar_summary"
    const val DELETE_MARKED = "dedup_delete_marked"
    const val CONFIRM_DELETE = "dedup_confirm_delete"
    const val WAITING = "dedup_waiting"
    const val UNDO = "dedup_undo"
    const val DELETE_STOP = "dedup_delete_stop"
    const val DELETE_RETRY = "dedup_delete_retry"
    const val DELETE_CLOSE = "dedup_delete_close"
    const val NO_DUPLICATES = "dedup_no_duplicates"
    const val RESULTS_LIST = "dedup_results_list"

    const val DETAIL = "dedup_detail"
    const val DETAIL_LIST = "dedup_detail_list"
    const val DETAIL_PREVIOUS = "dedup_detail_previous"
    const val DETAIL_NEXT = "dedup_detail_next"
    const val COMPARE = "dedup_compare"
    const val NOT_DUPLICATES = "dedup_not_duplicates"
    const val ACCEPT = "dedup_accept"
    const val DONE_NEXT = "dedup_done_next"
    const val COMPARE_SCREEN = "dedup_compare_screen"
    const val KEEP_A = "dedup_keep_a"
    const val KEEP_BOTH = "dedup_keep_both"
    const val KEEP_B = "dedup_keep_b"

    fun keep(path: String) = "dedup_keep_$path"

    fun delete(path: String) = "dedup_delete_$path"

    fun row(path: String) = "dedup_row_$path"

    fun filter(kind: SetKind) = "dedup_filter_${kind.name}"

    fun section(kind: SetKind) = "dedup_section_${kind.name}"

    fun level(level: SimilarityLevel) = "dedup_level_${level.name}"

    fun setCard(key: String) = "dedup_set_$key"
}
