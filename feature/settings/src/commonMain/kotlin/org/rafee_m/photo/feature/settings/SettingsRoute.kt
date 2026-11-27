package org.rafee_m.photo.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.rafee_m.photo.core.designsystem.theme.wallpaperColorsAvailable

/** Entry point for :app's navigation. [loaded] is the app's current copy (null if not read yet). */
@Composable
fun SettingsRoute(
    store: AppSettingsStore,
    loaded: AppSettings?,
    versionName: String,
    onBack: () -> Unit,
    onOpenSwiperSettings: () -> Unit,
    onOpenDedupSettings: () -> Unit = {},
) {
    val viewModel = viewModel { SettingsViewModel(store, loaded) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    // The theme needed the file before the first frame, so this is normally never null.
    settings?.let {
        SettingsScreen(
            settings = it,
            wallpaperColorsAvailable = wallpaperColorsAvailable,
            versionName = versionName,
            actions = SettingsActions(
                onBack = onBack,
                onThemeMode = viewModel::setThemeMode,
                onWallpaperColors = viewModel::useWallpaperColors,
                onPalette = viewModel::usePalette,
                onPureBlack = viewModel::setPureBlack,
                onOpenSwiperSettings = onOpenSwiperSettings,
                onOpenDedupSettings = onOpenDedupSettings,
            ),
        )
    }
}
