package org.rafee_m.photo

import android.app.UiModeManager
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.view.WindowCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.ThemePalette
import org.rafee_m.photo.feature.settings.AppSettings
import org.rafee_m.photo.feature.settings.ThemeMode
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** The real [MainActivity] draws with the stored app settings and follows a change while it runs. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp")
class ThemeSettingsTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val app get() = ApplicationProvider.getApplicationContext<PhotoApp>()

    /** Stores the change and waits until the app has it (the file is read on another thread). */
    private fun store(transform: (AppSettings) -> AppSettings) {
        val expected = runBlocking {
            app.appSettings.update(transform)
            app.appSettings.settings.first()
        }
        waitFor { app.appSettingsState.value == expected }
    }

    /** Waits for the app's settings to be read once (the first frame waits for the same). */
    private fun awaitLoaded() = waitFor { app.appSettingsState.value != null }

    /** Waits for [condition], running the main thread's queue (where the settings arrive) while it waits. */
    private fun waitFor(condition: () -> Boolean) = composeRule.waitUntil(TIMEOUT_MILLIS) {
        ShadowLooper.idleMainLooper()
        condition()
    }

    private fun ActivityScenario<MainActivity>.lightStatusBarIcons(): Boolean {
        var light = false
        onActivity { activity ->
            val window = activity.window
            light = WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
        }
        return light
    }

    /** The colour of the empty area at the bottom of the home screen: the theme's background. */
    private fun background(): Color {
        composeRule.waitForIdle()
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height * 19 / 20]
    }

    @Test
    fun theStoredThemeIsUsedWhenTheAppStarts() {
        store { it.copy(themeMode = ThemeMode.DARK, dynamicColor = false, pureBlack = true) }
        ActivityScenario.launch(MainActivity::class.java).use {
            awaitLoaded()
            assertEquals(Color.Black, background())
        }
    }

    @Test
    fun aChangedThemeAppliesWhileTheAppRuns() {
        store { it.copy(themeMode = ThemeMode.LIGHT, dynamicColor = false, palette = ThemePalette.BLUE) }
        ActivityScenario.launch(MainActivity::class.java).use {
            awaitLoaded()
            assertEquals(Color(0xFFF9F9FF), background()) // BlueLightColors.background
            store { it.copy(themeMode = ThemeMode.DARK, pureBlack = true) }
            assertEquals(Color.Black, background())
            store { it.copy(themeMode = ThemeMode.LIGHT, palette = ThemePalette.GREEN) }
            assertEquals(Color(0xFFFDFDF5), background()) // FallbackLightColors.background
        }
    }

    @Test
    fun statusBarIconsFollowTheAppsThemeNotTheSystems() {
        // Robolectric's system is in light mode: dark icons by default.
        store { it.copy(themeMode = ThemeMode.DARK) }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitLoaded()
            composeRule.waitForIdle()
            assertEquals("light icons on the dark theme", false, scenario.lightStatusBarIcons())
            store { it.copy(themeMode = ThemeMode.LIGHT) }
            composeRule.waitForIdle()
            assertEquals("dark icons on the light theme", true, scenario.lightStatusBarIcons())
        }
    }

    private fun systemNightMode(): Int =
        shadowOf(app.getSystemService(UiModeManager::class.java)).applicationNightMode

    @Test
    fun theThemeIsGivenToTheSystemSoTheSplashScreenMatches() {
        store { it.copy(themeMode = ThemeMode.DARK) }
        ActivityScenario.launch(MainActivity::class.java).use {
            awaitLoaded()
            waitFor { systemNightMode() == UiModeManager.MODE_NIGHT_YES }
            store { it.copy(themeMode = ThemeMode.LIGHT) }
            waitFor { systemNightMode() == UiModeManager.MODE_NIGHT_NO }
            store { it.copy(themeMode = ThemeMode.SYSTEM) }
            waitFor { systemNightMode() == UiModeManager.MODE_NIGHT_AUTO }
        }
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.R])
    fun beforeAndroid12TheThemeStillAppliesInsideTheApp() {
        // Android 8-11 have no per-app night mode: the splash follows the phone, the app its own setting.
        store { it.copy(themeMode = ThemeMode.DARK, dynamicColor = false, pureBlack = true) }
        ActivityScenario.launch(MainActivity::class.java).use {
            awaitLoaded()
            assertEquals(Color.Black, background())
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
