package org.rafee_m.photo

import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.settings.AppSettings
import org.rafee_m.photo.navigation.AppNavigation

/** The app's only activity: applies the theme from the app settings and hands the screen to [AppNavigation]. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val settingsState = (application as PhotoApp).appSettingsState
        // The first frame waits for the settings file (a few ms), so it is drawn in the user's theme.
        findViewById<View>(android.R.id.content).holdDrawingUntil { settingsState.value != null }
        setContent {
            val stored by settingsState.collectAsStateWithLifecycle()
            // Until the file is read nothing is drawn (holdDrawingUntil); composing meanwhile saves time.
            val settings = stored ?: AppSettings()
            val darkTheme = settings.themeMode.isDark(isSystemInDarkTheme())
            // Status and navigation bar icons follow the app's theme, not the system's (dark theme on a light phone).
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_NAVIGATION_SCRIM, DARK_NAVIGATION_SCRIM) {
                        darkTheme
                    },
                )
                onDispose {}
            }
            PhotoTheme(
                darkTheme = darkTheme,
                dynamicColor = settings.dynamicColor,
                palette = settings.palette,
                pureBlack = settings.pureBlack,
            ) {
                AppNavigation()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Decisions are saved in batches; make sure nothing is pending when the app leaves the screen.
        (application as PhotoApp).saveOpenSessions()
    }
}

// The scrims enableEdgeToEdge() uses by default behind 3-button navigation (they are private in androidx.activity).
private const val LIGHT_NAVIGATION_SCRIM = 0xE6FFFFFF.toInt()
private const val DARK_NAVIGATION_SCRIM = 0x801B1B1B.toInt()
