package org.rafee_m.photo.feature.batch

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.batch.clean.CleanActions
import org.rafee_m.photo.feature.batch.clean.CleanRun
import org.rafee_m.photo.feature.batch.clean.CleanRunActions
import org.rafee_m.photo.feature.batch.clean.CleanRunDialog
import org.rafee_m.photo.feature.batch.clean.CleanScreen
import org.rafee_m.photo.feature.batch.clean.CleanViewModel
import org.rafee_m.photo.feature.batch.rename.RenameActions
import org.rafee_m.photo.feature.batch.rename.RenameScreen
import org.rafee_m.photo.feature.batch.rename.RenameViewModel
import org.rafee_m.photo.feature.batch.tags.TagRun
import org.rafee_m.photo.feature.batch.tags.TagRunActions
import org.rafee_m.photo.feature.batch.tags.TagRunDialog
import org.rafee_m.photo.feature.batch.tags.TagViewModel
import org.rafee_m.photo.feature.batch.tags.TagsActions
import org.rafee_m.photo.feature.batch.tags.TagsScreen
import org.rafee_m.photo.feature.batch.tools.BatchToolsActions
import org.rafee_m.photo.feature.batch.tools.BatchToolsScreen
import org.rafee_m.photo.feature.batch.tools.BatchToolsViewModel

// Entry points for :app's navigation: each creates its screen's state holder and connects it to the stateless
// screen. A state holder lives as long as its screen is on the back stack.

/** The batch tools' list (the home card's screen), with the last rename to undo or to finish. */
@Composable
fun BatchToolsRoute(
    deps: BatchDependencies,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onClean: () -> Unit,
    onTags: () -> Unit,
) {
    val viewModel = viewModel { BatchToolsViewModel(deps) }
    val last by viewModel.last.collectAsStateWithLifecycle()
    val run by viewModel.run.collectAsStateWithLifecycle()
    BatchToolsScreen(
        last = last,
        losesFavourites = deps.losesFavourites,
        actions = BatchToolsActions(
            onBack = onBack,
            onRename = onRename,
            onClean = onClean,
            onTags = onTags,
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
            onToggle = viewModel::toggle,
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

/** Removes metadata from the photos in [sources]; [onDone] when the user is through with it. */
@Composable
@Suppress("LongParameterList") // what was picked, where the way leads, and the app's folder picker
fun CleanRoute(
    deps: BatchDependencies,
    sources: List<String>,
    mediaTypes: Set<MediaType>,
    folderPicker: FolderPickerSlot,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val viewModel = viewModel { CleanViewModel(deps, sources, mediaTypes) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val run by viewModel.run.collectAsStateWithLifecycle()
    Box {
        CleanScreen(
            state = state,
            recent = recent,
            actions = CleanActions(
                onBack = onBack,
                onChange = viewModel::change,
                onChangeNames = viewModel::changeNames,
                onToggle = viewModel::toggle,
                onPickFolder = folderPicker.start,
                onClean = viewModel::clean,
                sample = viewModel::sample,
            ),
            covered = folderPicker.open,
        )
        if (folderPicker.open) {
            folderPicker.content { folder -> viewModel.change { it.copy(folder = folder) } }
        }
    }
    CleanRunDialog(
        run,
        CleanRunActions(
            onStop = viewModel::stop,
            onRest = viewModel::continueWithRest,
            onClose = {
                // Nothing done: another try, from here.
                val leaves = (run as? CleanRun.Finished)?.let { it.done > 0 } == true
                viewModel.closeResult()
                if (leaves) onDone()
            },
        ),
    )
}

/** Changes the tags of the photos in [sources]; [onDone] when the user is through with it. */
@Composable
fun TagsRoute(
    deps: BatchDependencies,
    sources: List<String>,
    mediaTypes: Set<MediaType>,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val viewModel = viewModel { TagViewModel(deps, sources, mediaTypes) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val run by viewModel.run.collectAsStateWithLifecycle()
    TagsScreen(
        state = state,
        recent = recent,
        actions = TagsActions(
            onBack = onBack,
            onType = viewModel::type,
            onAdd = viewModel::add,
            onTap = viewModel::tap,
            onKeepDate = viewModel::keepDate,
            onToggle = viewModel::toggle,
            onStart = viewModel::start,
            onUndo = viewModel::undo,
        ),
        open = (run as? TagRun.Idle)?.open ?: 0,
    )
    TagRunDialog(
        run,
        TagRunActions(
            onStop = viewModel::stop,
            onUndo = viewModel::undo,
            onRest = viewModel::continueWithRest,
            onClose = {
                // Nothing done, or undone: another try, from here.
                val leaves = (run as? TagRun.Finished)?.let { it.done > 0 } == true
                viewModel.closeResult()
                if (leaves) onDone()
            },
        ),
    )
}

/** A screen under a page of its own: kept (with its state) but out of reach of TalkBack while covered. */
internal fun Modifier.hiddenWhile(covered: Boolean): Modifier = if (covered) clearAndSetSemantics {} else this
