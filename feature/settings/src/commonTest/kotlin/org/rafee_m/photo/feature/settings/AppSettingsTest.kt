package org.rafee_m.photo.feature.settings

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import org.rafee_m.photo.core.designsystem.theme.ThemePalette
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** How the app-wide settings are read from and written to the stored preferences. */
class AppSettingsTest {
    @Test
    fun nothingStoredMeansTheDefaults() {
        assertEquals(AppSettings(), emptyPreferences().toAppSettings())
        assertEquals(ThemeMode.SYSTEM, AppSettings().themeMode)
        assertTrue(AppSettings().dynamicColor)
        assertEquals(ThemePalette.GREEN, AppSettings().palette)
        assertFalse(AppSettings().pureBlack)
    }

    @Test
    fun everySettingSurvivesBeingStored() {
        val chosen = AppSettings(ThemeMode.DARK, dynamicColor = false, ThemePalette.ROSE, pureBlack = true)
        val preferences = mutablePreferencesOf().apply { putAppSettings(chosen) }
        assertEquals(chosen, preferences.toAppSettings())
    }

    @Test
    fun anUnknownStoredNameFallsBackToTheDefault() {
        // A palette or mode renamed or removed in a later version must not break reading.
        val preferences = mutablePreferencesOf(
            stringPreferencesKey("theme_mode") to "SEPIA",
            stringPreferencesKey("theme_palette") to "TEAL",
        )
        assertEquals(AppSettings(), preferences.toAppSettings())
    }

    @Test
    fun theThemeModeDecidesDarkOrFollowsTheSystem() {
        assertTrue(ThemeMode.SYSTEM.isDark(systemDark = true))
        assertFalse(ThemeMode.SYSTEM.isDark(systemDark = false))
        assertTrue(ThemeMode.DARK.isDark(systemDark = false))
        assertFalse(ThemeMode.LIGHT.isDark(systemDark = true))
    }
}
