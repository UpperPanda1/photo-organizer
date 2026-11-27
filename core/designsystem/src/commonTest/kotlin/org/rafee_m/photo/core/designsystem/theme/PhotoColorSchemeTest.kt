package org.rafee_m.photo.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Which colour scheme the app gets for each theme setting. */
class PhotoColorSchemeTest {
    private val wallpaper = FallbackDarkColors.copy(primary = Color(0xFF123456))

    @Test
    fun thePaletteChoosesTheSchemeWhenThereAreNoWallpaperColours() {
        assertEquals(BlueLightColors, photoColorScheme(darkTheme = false, dynamic = null, ThemePalette.BLUE, false))
        assertEquals(RoseDarkColors, photoColorScheme(darkTheme = true, dynamic = null, ThemePalette.ROSE, false))
    }

    @Test
    fun theGreenPaletteIsTheAppsOriginalOne() {
        assertEquals(FallbackLightColors, ThemePalette.GREEN.colorScheme(darkTheme = false))
        assertEquals(FallbackDarkColors, ThemePalette.GREEN.colorScheme(darkTheme = true))
    }

    @Test
    fun wallpaperColoursWinOverThePalette() {
        assertEquals(wallpaper, photoColorScheme(darkTheme = true, dynamic = wallpaper, ThemePalette.AMBER, false))
    }

    @Test
    fun everyPaletteLooksDifferentAndHasALightAndADarkScheme() {
        val primaries = ThemePalette.entries.map { it.colorScheme(darkTheme = false).primary }
        assertEquals(primaries.size, primaries.toSet().size, "each palette has its own primary colour")
        ThemePalette.entries.forEach { palette ->
            val light = palette.colorScheme(darkTheme = false)
            val dark = palette.colorScheme(darkTheme = true)
            assertTrue(light.surface.luminance() > 0.5f, "$palette light surface is light")
            assertTrue(dark.surface.luminance() < 0.1f, "$palette dark surface is dark")
        }
    }

    @Test
    fun pureBlackMakesTheDarkBackgroundBlackAndKeepsSurfacesApart() {
        ThemePalette.entries.forEach { palette ->
            val scheme = photoColorScheme(darkTheme = true, dynamic = null, palette, pureBlack = true)
            assertEquals(Color.Black, scheme.background, "$palette background")
            assertEquals(Color.Black, scheme.surface, "$palette surface")
            assertEquals(Color.Black, scheme.surfaceContainerLowest, "$palette lowest container")
            val containers = listOf(
                scheme.surfaceContainerLow,
                scheme.surfaceContainer,
                scheme.surfaceContainerHigh,
                scheme.surfaceContainerHighest,
            ).map { it.luminance() }
            assertTrue(containers.zipWithNext().all { (a, b) -> a < b }, "$palette containers still rise in steps")
            assertTrue(containers.first() > 0f, "$palette cards stay visible on black")
            val normal = palette.colorScheme(darkTheme = true)
            assertTrue(scheme.surfaceContainer.luminance() < normal.surfaceContainer.luminance(), "$palette darker")
            assertEquals(normal.primary, scheme.primary, "$palette accents unchanged")
        }
    }

    @Test
    fun pureBlackAlsoAppliesToWallpaperColours() {
        val scheme = photoColorScheme(darkTheme = true, dynamic = wallpaper, ThemePalette.GREEN, pureBlack = true)
        assertEquals(Color.Black, scheme.surface)
    }

    @Test
    fun pureBlackLeavesTheLightThemeAlone() {
        val light = photoColorScheme(darkTheme = false, dynamic = null, ThemePalette.PURPLE, pureBlack = true)
        assertEquals(PurpleLightColors, light)
        assertNotEquals(Color.Black, light.surface)
    }
}
