package org.rafee_m.photo.feature.batch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.batch.rename.RenameActions
import org.rafee_m.photo.feature.batch.rename.RenameScreen
import org.rafee_m.photo.feature.batch.rename.RenameViewModel
import org.rafee_m.photo.feature.batch.tools.BatchToolsActions
import org.rafee_m.photo.feature.batch.tools.BatchToolsScreen
import org.rafee_m.photo.feature.batch.tools.BatchToolsViewModel

// Entry points for :app's navigation: each creates its screen's state holder and connects it to the stateless
// screen. A state holder lives as long as its screen is on the back stack.

/** The batch tools' list (the home card's screen), with the last rename to undo or to finish. */
@Composable
fun BatchToolsRoute(deps: BatchDependencies, onBack: () -> Unit, onRename: () -> Unit) {
    val viewModel = viewModel { BatchToolsViewModel(deps) }
    val last by viewModel.last.collectAsStateWithLifecycle()
    val run by viewModel.run.collectAsStateWithLifecycle()
    BatchToolsScreen(
        last = last,
        losesFavourites = deps.losesFavourites,
        actions = BatchToolsActions(
            onBack = onBack,
            onRename = onRename,
            onContinue = viewModel::resume,
            onUndo = viewModel::undo,
            onLeave = viewModel::leaveAsItIs,
        ),
    )
    RenameRunDialog(run, RunActions(viewModel::stop, viewModel::resume, viewModel::undo, viewModel::closeResult))
}

/** Renames the photos and videos in [sources]; [onDone] when the user is through with it. */
@Composable
fun RenameRoute(
    deps: BatchDependencies,
    sources: List<String>,
    mediaTypes: Set<MediaType>,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val viewModel = viewModel { RenameViewModel(deps, sources, mediaTypes) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val run by viewModel.run.collectAsStateWithLifecycle()
    RenameScreen(
        state = state,
        recent = recent,
        actions = RenameActions(
            onBack = onBack,
            onChange = viewModel::change,
            onRename = viewModel::rename,
            sample = viewModel::sample,
        ),
    )
    RenameRunDialog(
        run,
        RunActions(
            onStop = viewModel::stop,
            onContinue = viewModel::resume,
            onUndo = viewModel::undo,
            onClose = {
                // Renamed or left half done: the tools' list offers what is next. Undone: another try, from here.
                val leaves = run is RenameRun.Renamed || run is RenameRun.Stopped || run is RenameRun.NotUndone
                viewModel.closeResult()
                if (leaves) onDone()
            },
        ),
    )
}

/** A screen under a page of its own: kept (with its state) but out of reach of TalkBack while covered. */
internal fun Modifier.hiddenWhile(covered: Boolean): Modifier = if (covered) clearAndSetSemantics {} else this
