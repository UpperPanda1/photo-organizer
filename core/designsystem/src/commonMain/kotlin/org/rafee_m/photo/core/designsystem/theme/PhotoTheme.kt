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
 *   (Android 12+). Everywhere else, and when false, the fixed palette in FallbackColors.kt is used.
 */
@Composable
fun PhotoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dynamicScheme = if (dynamicColor) dynamicColorScheme(darkTheme) else null
    val colorScheme = dynamicScheme ?: if (darkTheme) FallbackDarkColors else FallbackLightColors
    MaterialTheme(colorScheme = colorScheme, content = content)
}

/** The platform's wallpaper-based colour scheme, or null when the platform does not provide one. */
@Composable
internal expect fun dynamicColorScheme(darkTheme: Boolean): ColorScheme?
