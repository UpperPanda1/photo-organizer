package org.rafee_m.photo.feature.organizer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.rafee_m.photo.feature.organizer.picker.NewSessionActions
import org.rafee_m.photo.feature.organizer.picker.NewSessionScreen
import org.rafee_m.photo.feature.organizer.picker.NewSessionViewModel
import org.rafee_m.photo.feature.organizer.sessions.SessionsScreen
import org.rafee_m.photo.feature.organizer.sessions.SessionsViewModel

// Entry points for :app's navigation: each creates its screen's state holder and connects it to the
// stateless screen. A state holder lives as long as its screen is on the back stack.

@Composable
fun SessionsRoute(
    deps: OrganizerDependencies,
    onBack: () -> Unit,
    onNewSession: () -> Unit,
    onOpenSession: (Long) -> Unit,
) {
    val viewModel = viewModel { SessionsViewModel(deps.store) }
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    SessionsScreen(
        sessions = sessions,
        onBack = onBack,
        onNewSession = onNewSession,
        onOpenSession = onOpenSession,
        onRename = viewModel::rename,
        onDelete = viewModel::delete,
    )
}

/** [hasAccess] and [onRequestAccess] come from the platform (all-files access on Android). */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NewSessionRoute(
    deps: OrganizerDependencies,
    hasAccess: Boolean,
    onRequestAccess: () -> Unit,
    onClose: () -> Unit,
    onCreated: (Long) -> Unit,
) {
    val viewModel = viewModel { NewSessionViewModel(deps.library, deps.store) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(hasAccess) { if (hasAccess) viewModel.refresh() }
    // Back goes up one folder while browsing; at the top it leaves the screen as usual.
    BackHandler(enabled = state.folder != null) { viewModel.up() }
    NewSessionScreen(
        state = state,
        hasAccess = hasAccess,
        actions = NewSessionActions(
            onClose = onClose,
            onUp = { viewModel.up() },
            onRequestAccess = onRequestAccess,
            onOpenRoot = viewModel::openRoot,
            onOpen = viewModel::open,
            onOpenTrail = viewModel::openTrail,
            onToggle = viewModel::toggle,
            onToggleCurrentFolder = viewModel::toggleCurrentFolder,
            onMediaType = viewModel::setMediaType,
            onSort = viewModel::setSort,
            onStart = { viewModel.start(onCreated) },
        ),
    )
}
