package org.rafee_m.photo.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * The fixed colour palettes offered in Settings. Used when wallpaper colours are off or the platform has none
 * (Android 8-11). Green is the app's own palette (FallbackColors.kt); the others are generated
 * (PresetColors.kt, scripts/generate-palettes.mjs). Stored by name: renaming an entry resets that choice.
 */
enum class ThemePalette {
    GREEN,
    BLUE,
    PURPLE,
    ROSE,
    AMBER,
    ;

    /** The palette's full light or dark scheme. */
    fun colorScheme(darkTheme: Boolean): ColorScheme = when (this) {
        GREEN -> if (darkTheme) FallbackDarkColors else FallbackLightColors
        BLUE -> if (darkTheme) BlueDarkColors else BlueLightColors
        PURPLE -> if (darkTheme) PurpleDarkColors else PurpleLightColors
        ROSE -> if (darkTheme) RoseDarkColors else RoseLightColors
        AMBER -> if (darkTheme) AmberDarkColors else AmberLightColors
    }
}

/**
 * The app's colour scheme: the wallpaper's ([dynamic], when the platform has one and it is switched on), otherwise
 * [palette]'s. With [pureBlack] a dark scheme gets a black background for OLED screens (see [withPureBlack]).
 */
internal fun photoColorScheme(
    darkTheme: Boolean,
    dynamic: ColorScheme?,
    palette: ThemePalette,
    pureBlack: Boolean,
): ColorScheme {
    val scheme = dynamic ?: palette.colorScheme(darkTheme)
    return if (darkTheme && pureBlack) scheme.withPureBlack() else scheme
}

/** How far the raised dark surfaces (cards, tray, sheets) are pulled towards black in the pure-black theme. */
private const val PURE_BLACK_CONTAINER_DARKEN = 0.3f

/**
 * Black background and surface; raised surfaces darkened by 30 %, so cards and sheets still stand out clearly from the
 * black in the same steps as before and keep the palette's tint (by half they were barely visible: seen in the
 * settings screenshot). Accent colours are unchanged.
 */
private fun ColorScheme.withPureBlack(): ColorScheme {
    fun darker(color: Color) = lerp(color, Color.Black, PURE_BLACK_CONTAINER_DARKEN)
    return copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = darker(surfaceContainerLow),
        surfaceContainer = darker(surfaceContainer),
        surfaceContainerHigh = darker(surfaceContainerHigh),
        surfaceContainerHighest = darker(surfaceContainerHighest),
    )
}
