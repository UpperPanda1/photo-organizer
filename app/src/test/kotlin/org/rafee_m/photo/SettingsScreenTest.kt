package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.designsystem.theme.ThemePalette
import org.rafee_m.photo.feature.settings.AppSettings
import org.rafee_m.photo.feature.settings.SettingsActions
import org.rafee_m.photo.feature.settings.SettingsScreen
import org.rafee_m.photo.feature.settings.SettingsTestTags
import org.rafee_m.photo.feature.settings.ThemeMode

/** The main settings screen: what it shows and what each control reports. */
@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()
    private var settings by mutableStateOf(AppSettings())

    private fun show(wallpaperColorsAvailable: Boolean = true) {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                SettingsScreen(
                    settings = settings,
                    wallpaperColorsAvailable = wallpaperColorsAvailable,
                    versionName = "1.2.3",
                    actions = SettingsActions(
                        onBack = { events += "back" },
                        onThemeMode = { events += "mode $it" },
                        onWallpaperColors = { events += "wallpaper" },
                        onPalette = { events += "palette $it" },
                        onPureBlack = { events += "pure black $it" },
                        onOpenSwiperSettings = { events += "swiper" },
                    ),
                )
            }
        }
    }

    @Test
    fun theSettingsAreGroupedUnderDistinctHeadings() {
        show()
        listOf("Appearance", "Tools", "About").forEach { heading ->
            composeRule.onNodeWithText(heading).performScrollTo().assertIsDisplayed()
                .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        }
        composeRule.onNodeWithText("Version").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1.2.3").assertIsDisplayed()
    }

    @Test
    fun theThemeModeIsChosenWithTheSegmentedButtons() {
        show()
        composeRule.onNodeWithTag(SettingsTestTags.themeMode(ThemeMode.SYSTEM)).assertIsSelected()
        composeRule.onNodeWithTag(SettingsTestTags.themeMode(ThemeMode.DARK)).performClick()
        assertEquals(listOf("mode DARK"), events)
    }

    @Test
    fun wallpaperColorsAreTheFirstSwatchAndAPaletteReplacesThem() {
        show()
        composeRule.onNodeWithTag(SettingsTestTags.WALLPAPER_SWATCH).assertIsSelected()
        composeRule.onNodeWithTag(SettingsTestTags.palette(ThemePalette.ROSE)).performClick()
        assertEquals(listOf("palette ROSE"), events)

        settings = AppSettings(dynamicColor = false, palette = ThemePalette.ROSE)
        composeRule.onNodeWithTag(SettingsTestTags.palette(ThemePalette.ROSE)).assertIsSelected()
        composeRule.onNodeWithTag(SettingsTestTags.WALLPAPER_SWATCH).performClick()
        assertEquals(listOf("palette ROSE", "wallpaper"), events)
    }

    @Test
    fun withoutWallpaperColorsOnlyThePalettesAreOffered() {
        // Android 8-11: the stored "wallpaper colours on" means nothing; the chosen palette is what shows.
        show(wallpaperColorsAvailable = false)
        composeRule.onNodeWithTag(SettingsTestTags.WALLPAPER_SWATCH).assertDoesNotExist()
        composeRule.onNodeWithTag(SettingsTestTags.palette(ThemePalette.GREEN)).assertIsSelected()
    }

    @Test
    fun pureBlackIsOfferedOnlyWhenTheDarkThemeCanApply() {
        show()
        composeRule.onNodeWithTag(SettingsTestTags.PURE_BLACK).performScrollTo().assertIsEnabled().assertIsOff()
            .performClick()
        assertEquals(listOf("pure black true"), events)

        settings = AppSettings(themeMode = ThemeMode.LIGHT, pureBlack = true)
        composeRule.onNodeWithTag(SettingsTestTags.PURE_BLACK).assertIsNotEnabled().assertIsOn()
    }

    @Test
    fun theSwiperSettingsOpenFromTheToolsSection() {
        show()
        composeRule.onNodeWithTag(SettingsTestTags.SWIPER_SETTINGS).performScrollTo().performClick()
        assertEquals(listOf("swiper"), events)
    }
}
