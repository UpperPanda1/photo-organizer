package org.rafee_m.photo.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * App-wide Material 3 theme.
 *
 * @param darkTheme use the dark palette; follows the system setting by default.
 * @param dynamicColor use the wallpaper-based "Material You" palette where the platform has one
 *   (Android 12+). Everywhere else, and when false, [palette] is used.
 * @param palette the fixed palette used without wallpaper colours.
 * @param pureBlack black background in the dark theme (OLED screens); no effect in the light theme.
 */
@Composable
fun PhotoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    palette: ThemePalette = ThemePalette.GREEN,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dynamicScheme = if (dynamicColor) dynamicColorScheme(darkTheme) else null
    // Cheap (at most one copy of the scheme), and the theme recomposes only when a theme setting changes.
    val colorScheme = photoColorScheme(darkTheme, dynamicScheme, palette, pureBlack)
    MaterialTheme(colorScheme = colorScheme, typography = PhotoTypography, content = content)
}

/** The platform's wallpaper-based colour scheme, or null when the platform does not provide one. */
@Composable
internal expect fun dynamicColorScheme(darkTheme: Boolean): ColorScheme?

/** Whether this device can colour the app from its wallpaper (Android 12 and newer). */
expect val wallpaperColorsAvailable: Boolean

/** The wallpaper's colour scheme (to preview it in settings), or null where there is none. */
@Composable
fun wallpaperColorScheme(darkTheme: Boolean): ColorScheme? = dynamicColorScheme(darkTheme)
