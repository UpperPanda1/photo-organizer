package org.rafee_m.photo.feature.settings

import org.rafee_m.photo.core.designsystem.theme.ThemePalette

/** What the settings screen reports. */
class SettingsActions(
    val onBack: () -> Unit,
    val onThemeMode: (ThemeMode) -> Unit,
    /** Use the wallpaper's colours (Android 12+). */
    val onWallpaperColors: () -> Unit,
    /** Use this palette instead of the wallpaper's colours. */
    val onPalette: (ThemePalette) -> Unit,
    val onPureBlack: (Boolean) -> Unit,
    val onOpenSwiperSettings: () -> Unit,
    val onOpenDedupSettings: () -> Unit = {},
)
