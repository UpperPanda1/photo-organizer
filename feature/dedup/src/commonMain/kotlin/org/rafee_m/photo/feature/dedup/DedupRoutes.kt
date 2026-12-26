package org.rafee_m.photo.feature.dedup

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.Flow
import org.rafee_m.photo.core.data.FolderCheck
import org.rafee_m.photo.core.data.HashCache
import org.rafee_m.photo.feature.dedup.locations.LocationStep
import org.rafee_m.photo.feature.dedup.locations.LocationStepActions
import org.rafee_m.photo.feature.dedup.locations.LocationStepViewModel
import org.rafee_m.photo.feature.dedup.locations.SearchLocationsScreen
import org.rafee_m.photo.feature.dedup.locations.SearchLocationsViewModel
import org.rafee_m.photo.feature.dedup.results.Compare
import org.rafee_m.photo.feature.dedup.results.DeleteActions
import org.rafee_m.photo.feature.dedup.results.ResultsActions
import org.rafee_m.photo.feature.dedup.results.ResultsScreen
import org.rafee_m.photo.feature.dedup.results.ResultsState
import org.rafee_m.photo.feature.dedup.results.ResultsViewModel
import org.rafee_m.photo.feature.dedup.results.SetDetail
import org.rafee_m.photo.feature.dedup.results.SetDetailActions
import org.rafee_m.photo.feature.dedup.sessions.DedupSessionsScreen
import org.rafee_m.photo.feature.dedup.sessions.DedupSessionsViewModel
import org.rafee_m.photo.feature.dedup.settings.DedupSettingsScreen
import org.rafee_m.photo.feature.dedup.settings.DedupSettingsViewModel

// Entry points for :app's navigation: each creates its screen's state holder and connects it to the stateless
// screen. A state holder lives as long as its screen is on the back stack.

/** Settings → Find Duplicates. [loaded] is the app's current copy of the options (null if not read yet). */
@Composable
fun DedupSettingsRoute(
    store: DedupSettingsStore,
    hashes: HashCache,
    loaded: DedupConfig?,
    onBack: () -> Unit,
    onOpenSearchLocations: () -> Unit,
) {
    val viewModel = viewModel { DedupSettingsViewModel(store, hashes, loaded) }
    val config by viewModel.config.collectAsStateWithLifecycle()
    val saved by viewModel.savedCount.collectAsStateWithLifecycle()
    val locations by viewModel.searchLocations.collectAsStateWithLifecycle()
    config?.let {
        DedupSettingsScreen(
            config = it,
            savedCount = saved,
            searchLocations = locations,
            onOpenSearchLocations = onOpenSearchLocations,
            onBack = onBack,
            onChange = viewModel::change,
            onClearSaved = viewModel::clearSaved,
            onReset = viewModel::reset,
        )
    }
}

/**
 * Settings → Find Duplicates → Predefined search locations, with [folderPicker] (from the app) over it while adding.
 * Shows nothing for the moment before the list is read.
 */
@Composable
fun DedupSearchLocationsRoute(
    store: DedupSettingsStore,
    folders: FolderCheck,
    onBack: () -> Unit,
    folderPicker: FolderPickerSlot,
) {
    val viewModel = viewModel { SearchLocationsViewModel(store, folders) }
    OnShown(viewModel::look)
    val locations by viewModel.locations.collectAsStateWithLifecycle()
    val problems by viewModel.problems.collectAsStateWithLifecycle()
    Box {
        locations?.let {
            SearchLocationsScreen(
                locations = it,
                problems = problems,
                onBack = onBack,
                onAdd = folderPicker.start,
                onRemove = viewModel::remove,
                onReorder = viewModel::reorder,
                modifier = Modifier.hiddenWhile(folderPicker.open),
            )
        }
        if (folderPicker.open) folderPicker.content(viewModel::add)
    }
}

/**
 * A new scan's step after the picker: the predefined search locations ([picked] = what the picker handed over), with
 * [folderPicker] (from the app) over it while adding; [onStart] gets the scan's name and what it checks, and says
 * whether it could be saved. Shows nothing for the moment before the stored list is read.
 */
@Composable
fun DedupLocationStepRoute(
    store: DedupSettingsStore,
    folders: FolderCheck,
    picked: List<String>,
    onBack: () -> Unit,
    folderPicker: FolderPickerSlot,
    onStart: suspend (name: String, sources: List<String>) -> Boolean,
) {
    val viewModel = viewModel { LocationStepViewModel(store, folders, picked) }
    OnShown(viewModel::look)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val starting by viewModel.starting.collectAsStateWithLifecycle()
    val notSaved by viewModel.notSaved.collectAsStateWithLifecycle()
    Box {
        if (state.read) {
            LocationStep(
                state = state,
                picked = viewModel.picked,
                starting = starting,
                notSaved = notSaved,
                modifier = Modifier.hiddenWhile(folderPicker.open),
                actions = LocationStepActions(
                    onBack = onBack,
                    onSave = viewModel::save,
                    onToggle = viewModel::toggle,
                    onRemove = viewModel::remove,
                    onTickAll = viewModel::tickAll,
                    onAdd = folderPicker.start,
                    onStart = { viewModel.start(onStart) },
                ),
            )
        }
        if (folderPicker.open) folderPicker.content(viewModel::add)
    }
}

/** Runs [action] each time the screen comes to the front: what other apps can change is looked at again. */
@Composable
private fun OnShown(action: () -> Unit) = LifecycleResumeEffect(Unit) {
    action()
    onPauseOrDispose { }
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
 * One session's scan and results, with a set's detail and the comparison of two photos shown over them (one state
 * holder for all three: the scan is never repeated to open a set). [config] is the stored options: a change of what
 * to search scans again, any other change regroups at once (also when made in the settings opened from here).
 */
@OptIn(ExperimentalComposeUiApi::class)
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
    val delete by viewModel.delete.collectAsStateWithLifecycle()
    var openSet by rememberSaveable { mutableStateOf<String?>(null) }
    var comparing by rememberSaveable { mutableStateOf<List<String>?>(null) }
    val sets = (state as? ResultsState.Ready)?.results?.sets.orEmpty()
    val position = sets.indexOfFirst { it.key == openSet }
    val ready = state is ResultsState.Ready
    // A set that left the results (dismissed, its photos deleted) closes its detail; while a scan is still running
    // (also after the app was restarted) the set may come back, so it stays.
    LaunchedEffect(openSet, position, ready) {
        if (openSet != null && position < 0 && ready) {
            openSet = null
            comparing = null
        }
    }
    BackHandler(
        enabled = openSet != null && position >= 0
    ) { if (comparing != null) comparing = null else openSet = null }
    // Work only while this screen is shown: leaving it, or the app, pauses a scan and cancels a waiting delete.
    LifecycleStartEffect(viewModel) {
        viewModel.resume()
        onStopOrDispose { viewModel.pause() }
    }
    val set = sets.getOrNull(position)
    val pair = comparing
        ?.mapNotNull { path -> set?.members?.firstOrNull { it.file.path == path } }
        ?.takeIf { it.size == 2 }
    Box {
        ResultsScreen(
            name = name,
            state = state,
            modifier = Modifier.hiddenWhile(set != null), // only while a set is really shown over it
            actions = ResultsActions(
                onBack = onBack,
                onOpenSettings = onOpenSettings,
                onRescan = viewModel::rescan,
                onStop = viewModel::stop,
                onFilter = viewModel::setFilter,
                onLevel = viewModel::setLevel,
                onMarkAllSuggestions = viewModel::acceptAllSuggestions,
                onUnmarkAllSuggestions = viewModel::unmarkAllSuggestions,
                onOpenSet = {
                    viewModel.undoDelete() // the wait's banner would be hidden under the set: looking again cancels
                    openSet = it
                },
            ),
            delete = delete,
            deleteActions = DeleteActions(
                onDelete = viewModel::askDelete,
                onConfirm = viewModel::confirmDelete,
                onCancel = viewModel::cancelDelete,
                onUndo = viewModel::undoDelete,
                onStop = viewModel::stopDelete,
                onRetry = viewModel::retryDelete,
                onClose = viewModel::closeDeleteResult,
            ),
        )
        if (set != null) {
            SetDetail(
                set = set,
                position = position,
                count = sets.size,
                modifier = Modifier.hiddenWhile(pair != null),
                actions = SetDetailActions(
                    onClose = { openSet = null },
                    onPrevious = { openSet = sets.getOrNull(position - 1)?.key ?: openSet },
                    onNext = { openSet = sets.getOrNull(position + 1)?.key ?: openSet },
                    onKeep = viewModel::setKeep,
                    onAccept = { viewModel.acceptSuggestions(set.key) },
                    onNotDuplicates = {
                        openSet = sets.getOrNull(position + 1)?.key
                        viewModel.dismiss(set.key)
                    },
                    onCompare = { a, b -> comparing = listOf(a, b) },
                ),
            )
            if (pair != null) {
                val (a, b) = pair
                Compare(
                    a = a,
                    b = b,
                    onClose = { comparing = null },
                    onKeepA = {
                        viewModel.setKeep(a.file.path, true)
                        viewModel.setKeep(b.file.path, false)
                        comparing = null
                    },
                    onKeepBoth = {
                        viewModel.setKeep(a.file.path, true)
                        viewModel.setKeep(b.file.path, true)
                        comparing = null
                    },
                    onKeepB = {
                        viewModel.setKeep(b.file.path, true)
                        viewModel.setKeep(a.file.path, false)
                        comparing = null
                    },
                )
            }
        }
    }
}

/** A screen under an overlay: kept (with its state) but out of reach of TalkBack while covered. */
private fun Modifier.hiddenWhile(covered: Boolean): Modifier = if (covered) clearAndSetSemantics {} else this
