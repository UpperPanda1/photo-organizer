package org.rafee_m.photo.feature.organizer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.rafee_m.photo.core.session.UniversalPlacement
import org.rafee_m.photo.feature.organizer.picker.FolderStepActions
import org.rafee_m.photo.feature.organizer.picker.NewSessionActions
import org.rafee_m.photo.feature.organizer.picker.NewSessionScreen
import org.rafee_m.photo.feature.organizer.picker.NewSessionViewModel
import org.rafee_m.photo.feature.organizer.picker.PickedSources
import org.rafee_m.photo.feature.organizer.picker.PickerPurpose

/**
 * The organizer's picker for another tool: the same browsing, ticking and media choice, but its main button hands
 * the picked sources to [onPicked] instead of starting a session. [purpose]: whose picker it is.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PickSourcesRoute(
    deps: OrganizerDependencies,
    purpose: PickerPurpose,
    hasAccess: Boolean,
    onRequestAccess: () -> Unit,
    onClose: () -> Unit,
    onPicked: (PickedSources) -> Unit,
    showThumbnails: Boolean = false,
) {
    val viewModel = viewModel {
        NewSessionViewModel(deps.library, deps.store, deps.folders, UniversalPlacement.END)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(hasAccess) { if (hasAccess) viewModel.refresh() }
    BackHandler(enabled = state.folder != null) { viewModel.up() }
    NewSessionScreen(
        state = state,
        hasAccess = hasAccess,
        showThumbnails = showThumbnails,
        purpose = purpose,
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
            onNext = { viewModel.pickedSources(purpose)?.let(onPicked) },
            folders = NoFolderStep,
            onStart = {},
        ),
    )
}

/** The folder step never shows when only sources are picked. */
private val NoFolderStep = FolderStepActions({}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> })
