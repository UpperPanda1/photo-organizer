package org.rafee_m.photo.feature.dedup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.rafee_m.photo.core.data.HashCache
import org.rafee_m.photo.feature.dedup.settings.DedupSettingsScreen
import org.rafee_m.photo.feature.dedup.settings.DedupSettingsViewModel

// Entry points for :app's navigation: each creates its screen's state holder and connects it to the stateless
// screen. A state holder lives as long as its screen is on the back stack.

/** Settings → Find Duplicates. [loaded] is the app's current copy of the options (null if not read yet). */
@Composable
fun DedupSettingsRoute(store: DedupSettingsStore, hashes: HashCache, loaded: DedupConfig?, onBack: () -> Unit) {
    val viewModel = viewModel { DedupSettingsViewModel(store, hashes, loaded) }
    val config by viewModel.config.collectAsStateWithLifecycle()
    val saved by viewModel.savedCount.collectAsStateWithLifecycle()
    config?.let {
        DedupSettingsScreen(
            config = it,
            savedCount = saved,
            onBack = onBack,
            onChange = viewModel::change,
            onClearSaved = viewModel::clearSaved,
            onReset = viewModel::reset,
        )
    }
}
