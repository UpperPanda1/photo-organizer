package org.rafee_m.photo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.designsystem.theme.ThemePalette
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.settings.SwiperSettingsScreen
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersScreen
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersState
import org.rafee_m.photo.feature.settings.AppSettings
import org.rafee_m.photo.feature.settings.SettingsActions
import org.rafee_m.photo.feature.settings.SettingsScreen
import org.rafee_m.photo.feature.settings.ThemeMode
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Golden images of the settings pages; the main one drawn in the theme its settings choose. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class SettingsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(name: String, settings: AppSettings, wallpaperColors: Boolean = false, fontScale: Float = 1f) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                // The palette, not the machine's wallpaper colours, so the image is the same everywhere.
                PhotoTheme(
                    darkTheme = settings.themeMode == ThemeMode.DARK,
                    dynamicColor = false,
                    palette = settings.palette,
                    pureBlack = settings.pureBlack,
                ) {
                    SettingsScreen(
                        settings = settings,
                        wallpaperColorsAvailable = wallpaperColors,
                        versionName = "0.1.0",
                        actions = SettingsActions({}, {}, {}, {}, {}, {}),
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun settingsLight() = capture("settings_light", AppSettings(themeMode = ThemeMode.LIGHT, dynamicColor = false))

    @Test
    fun settingsDark() = capture(
        "settings_dark",
        AppSettings(themeMode = ThemeMode.DARK, dynamicColor = false, palette = ThemePalette.ROSE),
    )

    @Test
    fun settingsPureBlack() = capture(
        "settings_pure_black",
        AppSettings(themeMode = ThemeMode.DARK, dynamicColor = false, palette = ThemePalette.BLUE, pureBlack = true),
    )

    @Test
    @Config(qualifiers = "w320dp-h533dp-xhdpi")
    fun settingsSmallScreenLargeFont() = capture(
        "settings_small_large_font",
        AppSettings(themeMode = ThemeMode.LIGHT),
        wallpaperColors = true,
        fontScale = 1.5f,
    )

    private fun captureSwiper(name: String, config: SwiperConfig, darkTheme: Boolean) {
        composeRule.setContent {
            PhotoTheme(darkTheme = darkTheme, dynamicColor = false) {
                SwiperSettingsScreen(
                    config = config,
                    universalFolders = listOf("Family"),
                    onBack = {},
                    onChange = {},
                    onReset = {},
                    onOpenUniversalFolders = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    /** The whole page at once (a very tall screen). */
    @Test
    @Config(qualifiers = "w411dp-h2700dp-xxhdpi")
    fun swiperSettingsLight() = captureSwiper("swiper_settings_light", SwiperConfig(), darkTheme = false)

    /** Tray and strip hidden: their options are shown disabled. */
    @Test
    @Config(qualifiers = "w411dp-h2700dp-xxhdpi")
    fun swiperSettingsDarkTrayHidden() = captureSwiper(
        "swiper_settings_dark_hidden",
        SwiperConfig(trayVisible = false, stripVisible = false, swapDirections = true),
        darkTheme = true,
    )

    @Test
    fun universalFoldersLight() {
        fun folder(id: Long, name: String, color: Int, universal: Boolean) =
            TargetFolder(id, "/storage/emulated/0/Pictures/$name", name, color, universal)
        composeRule.setContent {
            PhotoTheme(darkTheme = false, dynamicColor = false) {
                UniversalFoldersScreen(
                    state = UniversalFoldersState(
                        universal = listOf(folder(2, "Family", 1, true), folder(4, "Documents", 3, true)),
                        others = listOf(folder(1, "Cats", 0, false), folder(3, "Trips 2025", 2, false)),
                    ),
                    onBack = {},
                    onAdd = {},
                    onRemove = {},
                    onMove = { _, _ -> },
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/universal_folders_light.png")
    }
}
