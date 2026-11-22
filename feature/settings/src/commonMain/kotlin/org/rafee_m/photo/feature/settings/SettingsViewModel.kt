package org.rafee_m.photo.feature.settings

import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.designsystem.theme.ThemePalette

/**
 * Holds the settings screen's state: the stored app settings (starting from [initial], the app's already loaded copy,
 * so the first frame is complete), and writes each change in one step.
 */
class SettingsViewModel(private val store: AppSettingsStore, initial: AppSettings?) : ViewModel() {
    val settings: StateFlow<AppSettings?> =
        store.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initial)

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }

    fun useWallpaperColors() = update { it.copy(dynamicColor = true) }

    fun usePalette(palette: ThemePalette) = update { it.copy(dynamicColor = false, palette = palette) }

    fun setPureBlack(on: Boolean) = update { it.copy(pureBlack = on) }

    private fun update(transform: (AppSettings) -> AppSettings) {
        // A change made just before leaving the screen is still written.
        viewModelScope.launch { withContext(NonCancellable) { store.update(transform) } }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
