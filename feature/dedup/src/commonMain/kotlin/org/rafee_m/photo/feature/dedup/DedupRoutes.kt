package org.rafee_m.photo.feature.dedup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.Flow
import org.rafee_m.photo.core.data.HashCache
import org.rafee_m.photo.feature.dedup.results.ResultsActions
import org.rafee_m.photo.feature.dedup.results.ResultsScreen
import org.rafee_m.photo.feature.dedup.results.ResultsViewModel
import org.rafee_m.photo.feature.dedup.sessions.DedupSessionsScreen
import org.rafee_m.photo.feature.dedup.sessions.DedupSessionsViewModel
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

/** Find Duplicates' session list (the home card's tool). */
@Composable
fun DedupSessionsRoute(
    deps: DedupDependencies,
    onBack: () -> Unit,
    onNewScan: () -> Unit,
    onOpenSession: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val viewModel = viewModel { DedupSessionsViewModel(deps.store) }
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    DedupSessionsScreen(
        sessions = sessions,
        onBack = onBack,
        onNewScan = onNewScan,
        onOpenSession = onOpenSession,
        onOpenSettings = onOpenSettings,
        onRename = viewModel::rename,
        onDelete = viewModel::delete,
    )
}

/**
 * One session's scan and results. [config] is the stored options: a change of what to search scans again, any other
 * change regroups at once (also when made in the settings opened from here).
 */
@Composable
fun DedupResultsRoute(
    deps: DedupDependencies,
    sessionId: Long,
    config: Flow<DedupConfig>,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val viewModel = viewModel { ResultsViewModel(deps, sessionId, config) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val name by viewModel.name.collectAsStateWithLifecycle()
    ResultsScreen(
        name = name,
        state = state,
        actions = ResultsActions(
            onBack = onBack,
            onOpenSettings = onOpenSettings,
            onRescan = viewModel::rescan,
            onStop = viewModel::stop,
            onFilter = viewModel::setFilter,
            onLevel = viewModel::setLevel,
            onMarkAllSuggestions = viewModel::acceptAllSuggestions,
            onOpenSet = {},
        ),
    )
}
