package org.rafee_m.photo.feature.settings

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.component.SettingsCustom
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsHeading
import org.rafee_m.photo.core.designsystem.component.SettingsInfo
import org.rafee_m.photo.core.designsystem.component.SettingsLink
import org.rafee_m.photo.core.designsystem.component.SettingsSegmented
import org.rafee_m.photo.core.designsystem.component.SettingsSwitch
import org.rafee_m.photo.feature.settings.resources.Res
import org.rafee_m.photo.feature.settings.resources.settings_about
import org.rafee_m.photo.feature.settings.resources.settings_appearance
import org.rafee_m.photo.feature.settings.resources.settings_back
import org.rafee_m.photo.feature.settings.resources.settings_colors
import org.rafee_m.photo.feature.settings.resources.settings_colors_palette
import org.rafee_m.photo.feature.settings.resources.settings_colors_wallpaper
import org.rafee_m.photo.feature.settings.resources.settings_dedup
import org.rafee_m.photo.feature.settings.resources.settings_dedup_summary
import org.rafee_m.photo.feature.settings.resources.settings_license
import org.rafee_m.photo.feature.settings.resources.settings_license_summary
import org.rafee_m.photo.feature.settings.resources.settings_privacy
import org.rafee_m.photo.feature.settings.resources.settings_privacy_summary
import org.rafee_m.photo.feature.settings.resources.settings_pure_black
import org.rafee_m.photo.feature.settings.resources.settings_pure_black_off
import org.rafee_m.photo.feature.settings.resources.settings_pure_black_summary
import org.rafee_m.photo.feature.settings.resources.settings_swiper
import org.rafee_m.photo.feature.settings.resources.settings_swiper_summary
import org.rafee_m.photo.feature.settings.resources.settings_theme
import org.rafee_m.photo.feature.settings.resources.settings_theme_dark
import org.rafee_m.photo.feature.settings.resources.settings_theme_light
import org.rafee_m.photo.feature.settings.resources.settings_theme_system
import org.rafee_m.photo.feature.settings.resources.settings_title
import org.rafee_m.photo.feature.settings.resources.settings_tools
import org.rafee_m.photo.feature.settings.resources.settings_version

/**
 * The app's settings: appearance (theme, colours, pure black), an entry per tool's own settings page, and facts about
 * the app. Stateless. [wallpaperColorsAvailable] is false where the platform has no wallpaper colours (Android 8-11).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    wallpaperColorsAvailable: Boolean,
    versionName: String,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.settings_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
            Appearance(settings, wallpaperColorsAvailable, actions)
            SettingsHeading(stringResource(Res.string.settings_tools))
            SettingsGroup {
                SettingsLink(
                    title = stringResource(Res.string.settings_swiper),
                    summary = stringResource(Res.string.settings_swiper_summary),
                    icon = Icons.Rounded.Swipe,
                    onClick = actions.onOpenSwiperSettings,
                    modifier = Modifier.testTag(SettingsTestTags.SWIPER_SETTINGS),
                )
                SettingsLink(
                    title = stringResource(Res.string.settings_dedup),
                    summary = stringResource(Res.string.settings_dedup_summary),
                    icon = Icons.Rounded.ContentCopy,
                    onClick = actions.onOpenDedupSettings,
                    modifier = Modifier.testTag(SettingsTestTags.DEDUP_SETTINGS),
                )
            }
            SettingsHeading(stringResource(Res.string.settings_about))
            SettingsGroup {
                SettingsInfo(stringResource(Res.string.settings_version), versionName, icon = Icons.Rounded.Info)
                SettingsInfo(
                    stringResource(Res.string.settings_license),
                    stringResource(Res.string.settings_license_summary),
                    icon = Icons.Rounded.Code,
                )
                SettingsInfo(
                    stringResource(Res.string.settings_privacy),
                    stringResource(Res.string.settings_privacy_summary),
                    icon = Icons.Rounded.Lock,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Appearance(settings: AppSettings, wallpaperColorsAvailable: Boolean, actions: SettingsActions) {
    val darkTheme = settings.themeMode.isDark(isSystemInDarkTheme())
    val usingWallpaper = wallpaperColorsAvailable && settings.dynamicColor
    SettingsHeading(stringResource(Res.string.settings_appearance))
    SettingsGroup {
        SettingsSegmented(
            title = stringResource(Res.string.settings_theme),
            icon = Icons.Rounded.DarkMode,
            options = ThemeMode.entries,
            selected = settings.themeMode,
            label = { stringResource(it.label) },
            onSelect = actions.onThemeMode,
            optionTag = SettingsTestTags::themeMode,
        )
        SettingsCustom(
            title = stringResource(Res.string.settings_colors),
            summary = if (usingWallpaper) {
                stringResource(Res.string.settings_colors_wallpaper)
            } else {
                stringResource(Res.string.settings_colors_palette, stringResource(settings.palette.label))
            },
            icon = Icons.Rounded.Palette,
        ) {
            ColorSwatches(settings, wallpaperColorsAvailable, darkTheme, actions.onWallpaperColors, actions.onPalette)
        }
        val canBeBlack = settings.themeMode != ThemeMode.LIGHT
        SettingsSwitch(
            title = stringResource(Res.string.settings_pure_black),
            summary = stringResource(
                if (canBeBlack) Res.string.settings_pure_black_summary else Res.string.settings_pure_black_off,
            ),
            icon = Icons.Rounded.Contrast,
            checked = settings.pureBlack,
            onCheckedChange = actions.onPureBlack,
            enabled = canBeBlack,
            modifier = Modifier.testTag(SettingsTestTags.PURE_BLACK),
        )
    }
}

private val ThemeMode.label
    get() = when (this) {
        ThemeMode.SYSTEM -> Res.string.settings_theme_system
        ThemeMode.LIGHT -> Res.string.settings_theme_light
        ThemeMode.DARK -> Res.string.settings_theme_dark
    }
