package org.rafee_m.photo.feature.settings

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import org.rafee_m.photo.core.designsystem.theme.ThemePalette

/** Light, dark, or whatever the system uses. Stored by name. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    /** Whether the dark theme applies when the system is in dark mode or not ([systemDark]). */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
}

/** The settings that apply to the whole app (Settings → Appearance). */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Wallpaper-based colours where the platform has them (Android 12+); otherwise [palette]. */
    val dynamicColor: Boolean = true,
    val palette: ThemePalette = ThemePalette.GREEN,
    /** Black background in the dark theme (OLED screens). */
    val pureBlack: Boolean = false,
)

private val ThemeModeKey = stringPreferencesKey("theme_mode")
private val DynamicColorKey = booleanPreferencesKey("theme_dynamic_color")
private val PaletteKey = stringPreferencesKey("theme_palette")
private val PureBlackKey = booleanPreferencesKey("theme_pure_black")

/** Reads the app settings; anything missing or unknown (e.g. a removed palette) is the default. */
internal fun Preferences.toAppSettings(): AppSettings {
    val defaults = AppSettings()
    return AppSettings(
        themeMode = enumOrNull<ThemeMode>(this[ThemeModeKey]) ?: defaults.themeMode,
        dynamicColor = this[DynamicColorKey] ?: defaults.dynamicColor,
        palette = enumOrNull<ThemePalette>(this[PaletteKey]) ?: defaults.palette,
        pureBlack = this[PureBlackKey] ?: defaults.pureBlack,
    )
}

/** Writes every app setting; other keys in the same file (another tool's settings) are left alone. */
internal fun MutablePreferences.putAppSettings(settings: AppSettings) {
    this[ThemeModeKey] = settings.themeMode.name
    this[DynamicColorKey] = settings.dynamicColor
    this[PaletteKey] = settings.palette.name
    this[PureBlackKey] = settings.pureBlack
}

private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? = enumValues<E>().firstOrNull { it.name == name }
