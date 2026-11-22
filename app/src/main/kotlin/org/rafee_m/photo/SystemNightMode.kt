package org.rafee_m.photo

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import org.rafee_m.photo.feature.settings.ThemeMode

/**
 * Tells Android 12+ which light/dark mode this app uses, so the system's splash screen and the window shown before
 * the first frame match the app's theme instead of the phone's. Android keeps it for the app across restarts; a
 * change while the app runs restarts the screen (a configuration change) and the back stack is kept. Android 8-11
 * have no such setting: there the splash follows the phone and only the app's own screens follow the choice.
 */
internal fun Context.shareNightModeWithSystem(mode: ThemeMode) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val uiModeManager = getSystemService(UiModeManager::class.java) ?: return
    uiModeManager.setApplicationNightMode(
        when (mode) {
            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
        },
    )
}
