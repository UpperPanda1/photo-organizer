package org.rafee_m.photo.feature.organizer.settings

import org.rafee_m.photo.core.session.UniversalPlacement
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.TrayPosition
import org.rafee_m.photo.feature.organizer.TrayStyle

/** Identifiers tests use to find the controls of Settings → Swipe & Organize. */
object SwiperSettingsTestTags {
    const val SWAP = "swiper_settings_swap"
    const val DISTANCE = "swiper_settings_distance"
    const val SAME_DISTANCE_UP_DOWN = "swiper_settings_same_distance_up_down"
    const val FLICK = "swiper_settings_flick"
    const val HAPTICS = "swiper_settings_haptics"
    const val FILE_NAME = "swiper_settings_file_name"
    const val DATE = "swiper_settings_date"
    const val SIZE = "swiper_settings_size"
    const val OPEN_BUTTON = "swiper_settings_open_button"
    const val FULL_SCREEN_BUTTON = "swiper_settings_full_screen_button"
    const val TRAY = "swiper_settings_tray"
    const val PAGE_FLIP = "swiper_settings_page_flip"
    const val CARRY = "swiper_settings_carry"
    const val STRIP = "swiper_settings_strip"
    const val STRIP_SIZE = "swiper_settings_strip_size"
    const val STRIP_NUMBERS = "swiper_settings_strip_numbers"
    const val DEFAULT_SORT = "swiper_settings_default_sort"
    const val PICKER_THUMBNAILS = "swiper_settings_picker_thumbnails"
    const val PRELOAD = "swiper_settings_preload"
    const val RESET = "swiper_settings_reset"
    const val UNIVERSAL_FOLDERS = "swiper_settings_universal_folders"
    const val CONFIRM_RESET = "swiper_settings_confirm_reset"

    fun trayPosition(position: TrayPosition) = "swiper_settings_tray_${position.name.lowercase()}"

    fun trayStyle(style: TrayStyle) = "swiper_settings_style_${style.name.lowercase()}"

    fun gridRows(rows: Int) = "swiper_settings_grid_rows_$rows"

    fun universalPlacement(placement: UniversalPlacement) =
        "swiper_settings_universal_${placement.name.lowercase()}"

    fun sort(choice: SortChoice) = "swiper_settings_sort_${choice.name.lowercase()}"
}
