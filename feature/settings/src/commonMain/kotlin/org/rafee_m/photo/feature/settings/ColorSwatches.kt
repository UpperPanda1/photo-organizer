package org.rafee_m.photo.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.theme.ThemePalette
import org.rafee_m.photo.core.designsystem.theme.wallpaperColorScheme
import org.rafee_m.photo.feature.settings.resources.Res
import org.rafee_m.photo.feature.settings.resources.settings_palette_amber
import org.rafee_m.photo.feature.settings.resources.settings_palette_blue
import org.rafee_m.photo.feature.settings.resources.settings_palette_green
import org.rafee_m.photo.feature.settings.resources.settings_palette_purple
import org.rafee_m.photo.feature.settings.resources.settings_palette_rose
import org.rafee_m.photo.feature.settings.resources.settings_palette_wallpaper

// The swatches take the home screen's card shape (mirrored large and small corners), so the colour choice looks like
// a small preview of the app in that colour.
private val SwatchShape = RoundedCornerShape(
    topStartPercent = 38,
    topEndPercent = 12,
    bottomEndPercent = 38,
    bottomStartPercent = 12,
)
private val SwatchSize = 52.dp
private val SwatchGap = 6.dp
private val SelectedRing = 2.dp
private val RingGap = 3.dp
private val MarkSize = 18.dp
private const val DOT_FRACTION = 0.42f

/** The name shown and read out for a palette. */
internal val ThemePalette.label: StringResource
    get() = when (this) {
        ThemePalette.GREEN -> Res.string.settings_palette_green
        ThemePalette.BLUE -> Res.string.settings_palette_blue
        ThemePalette.PURPLE -> Res.string.settings_palette_purple
        ThemePalette.ROSE -> Res.string.settings_palette_rose
        ThemePalette.AMBER -> Res.string.settings_palette_amber
    }

/**
 * One row of colour choices: the wallpaper's colours first (where the device has them), then every palette, each
 * shown in its own colours for the current light or dark theme ([darkTheme]).
 */
@Composable
internal fun ColorSwatches(
    settings: AppSettings,
    wallpaperColorsAvailable: Boolean,
    darkTheme: Boolean,
    onWallpaperColors: () -> Unit,
    onPalette: (ThemePalette) -> Unit,
) {
    val wallpaperSelected = wallpaperColorsAvailable && settings.dynamicColor
    // Fixed, finger-sized swatches; on a narrow screen the row scrolls sideways instead of shrinking them, and opens
    // scrolled so the chosen one is in view.
    val selectedIndex = when {
        wallpaperSelected -> 0
        wallpaperColorsAvailable -> settings.palette.ordinal + 1
        else -> settings.palette.ordinal
    }
    val step = with(LocalDensity.current) { (SwatchSize + SwatchGap).roundToPx() }
    val scroll = rememberScrollState(initial = (selectedIndex - 1).coerceAtLeast(0) * step)
    Row(
        horizontalArrangement = Arrangement.spacedBy(SwatchGap),
        modifier = Modifier.fillMaxWidth().horizontalScroll(scroll).selectableGroup(),
    ) {
        if (wallpaperColorsAvailable) {
            val scheme = wallpaperColorScheme(darkTheme) ?: MaterialTheme.colorScheme
            Swatch(
                scheme = scheme,
                label = stringResource(Res.string.settings_palette_wallpaper),
                selected = wallpaperSelected,
                onClick = onWallpaperColors,
                modifier = Modifier.testTag(SettingsTestTags.WALLPAPER_SWATCH),
                marker = {
                    Icon(Icons.Rounded.Wallpaper, null, tint = scheme.onPrimary, modifier = Modifier.size(MarkSize))
                },
            )
        }
        ThemePalette.entries.forEach { palette ->
            Swatch(
                scheme = palette.colorScheme(darkTheme),
                label = stringResource(palette.label),
                selected = !wallpaperSelected && settings.palette == palette,
                onClick = { onPalette(palette) },
                modifier = Modifier.testTag(SettingsTestTags.palette(palette)),
            )
        }
    }
}

@Composable
private fun Swatch(
    scheme: ColorScheme,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    marker: (@Composable () -> Unit)? = null,
) {
    val ring = MaterialTheme.colorScheme.primary
    Box(
        contentAlignment = Alignment.Center,
        // The whole 52 dp square is the touch target; the colour sits inside the selection ring.
        modifier = modifier
            .size(SwatchSize)
            .clip(SwatchShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label }
            .then(if (selected) Modifier.border(SelectedRing, ring, SwatchShape) else Modifier)
            .padding(SelectedRing + RingGap)
            .clip(SwatchShape)
            .background(scheme.primaryContainer),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize(DOT_FRACTION)
                .background(scheme.primary, CircleShape),
        ) {
            if (selected) {
                Icon(Icons.Rounded.Check, null, tint = scheme.onPrimary, modifier = Modifier.size(MarkSize))
            } else {
                marker?.invoke()
            }
        }
    }
}
