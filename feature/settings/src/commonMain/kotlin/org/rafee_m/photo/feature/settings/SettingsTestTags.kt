package org.rafee_m.photo.feature.settings

import org.rafee_m.photo.core.designsystem.theme.ThemePalette

/** Identifiers tests use to find the settings screen's controls. */
object SettingsTestTags {
    const val WALLPAPER_SWATCH = "settings_wallpaper_swatch"
    const val PURE_BLACK = "settings_pure_black"
    const val DEDUP_SETTINGS = "settings_dedup"
    const val SWIPER_SETTINGS = "settings_swiper"

    fun themeMode(mode: ThemeMode) = "settings_theme_${mode.name.lowercase()}"

    fun palette(palette: ThemePalette) = "settings_palette_${palette.name.lowercase()}"
}
