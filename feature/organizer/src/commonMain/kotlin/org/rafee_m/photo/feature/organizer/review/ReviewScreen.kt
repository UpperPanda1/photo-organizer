package org.rafee_m.photo.feature.organizer.review

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.media.formatSize
import org.rafee_m.photo.core.media.thumbnailModel
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.organizer_back
import org.rafee_m.photo.feature.organizer.resources.organizer_cancel
import org.rafee_m.photo.feature.organizer.resources.review_apply
import org.rafee_m.photo.feature.organizer.resources.review_change_title
import org.rafee_m.photo.feature.organizer.resources.review_delete
import org.rafee_m.photo.feature.organizer.resources.review_effect
import org.rafee_m.photo.feature.organizer.resources.review_keep
import org.rafee_m.photo.feature.organizer.resources.review_move_to
import org.rafee_m.photo.feature.organizer.resources.review_nothing
import org.rafee_m.photo.feature.organizer.resources.review_restart
import org.rafee_m.photo.feature.organizer.resources.review_title
import org.rafee_m.photo.feature.organizer.resources.review_undecided
import org.rafee_m.photo.feature.organizer.resources.swipe_missing

/**
 * Every decision of the session, grouped (delete, move per folder, keep, undecided) with counts and sizes, as a
 * thumbnail grid. Tap a thumbnail to change its decision. One primary Apply button shows what applying will do.
 * Apply asks for confirmation, then shows progress (can be stopped) and the result with any failures.
 * Stateless apart from which sections are open.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun ReviewScreen(
    screen: ReviewScreenState,
    onBack: () -> Unit,
    onChange: (index: Int, decision: Decision, folderId: Long?) -> Unit,
    modifier: Modifier = Modifier,
    apply: ApplyState = ApplyState.Idle,
    onConfirmApply: () -> Unit = {},
    onStopApply: () -> Unit = {},
    onCloseResult: () -> Unit = {},
    onRestart: () -> Unit = {},
    onSortSection: (key: String, SortChoice?) -> Unit = { _, _ -> },
    selection: ReviewSelection? = null,
) {
    var confirming by remember { mutableStateOf(false) }
    var confirmingRestart by remember { mutableStateOf(false) }
    val state = (screen as? ReviewScreenState.Ready)?.state
    // Keep and undecided can be thousands of photos: closed until asked for.
    var collapsed by rememberSaveable { mutableStateOf(setOf(Decision.KEEP.key(), Decision.UNDECIDED.key())) }
    var changing by remember { mutableStateOf<ReviewItem?>(null) }
    // Back ends selecting before it leaves the screen.
    BackHandler(enabled = selection?.active == true) { selection?.onClear?.invoke() }
    Scaffold(
        modifier = modifier,
        topBar = {
            if (selection != null && selection.active && state != null) {
                SelectionBar(selection, state.folders)
            } else {
                ReviewTopBar(state, onBack, onRestart = { confirmingRestart = true })
            }
        },
        bottomBar = { if (state != null) ApplyBar(state) { confirming = true } },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (screen) {
                ReviewScreenState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                ReviewScreenState.Missing ->
                    Text(stringResource(Res.string.swipe_missing), Modifier.align(Alignment.Center))
                is ReviewScreenState.Ready -> ReviewGrid(
                    sections = screen.state.sections,
                    collapsed = collapsed,
                    onToggleSection = { key -> collapsed = if (key in collapsed) collapsed - key else collapsed + key },
                    onItem = { changing = it },
                    onSort = onSortSection,
                    selection = selection,
                )
            }
        }
    }
    if (confirming && state != null) {
        ConfirmApplyDialog(
            state = state,
            onConfirm = {
                confirming = false
                onConfirmApply()
            },
            onDismiss = { confirming = false },
        )
    }
    if (confirmingRestart) {
        ConfirmRestartDialog(
            onConfirm = {
                confirmingRestart = false
                onRestart()
            },
            onDismiss = { confirmingRestart = false },
        )
    }
    ApplyProgress(apply, onStopApply, onCloseResult)
    val target = changing
    if (target != null && state != null) {
        ChangeDialog(
            entry = target,
            folders = state.folders,
            onPick = { decision, folderId ->
                onChange(target.index, decision, folderId)
                changing = null
            },
            onDismiss = { changing = null },
        )
    }
}

/** Title (with the session's name), back, and Restart once the session is loaded. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewTopBar(state: ReviewState?, onBack: () -> Unit, onRestart: () -> Unit) {
    TopAppBar(
        title = {
            Column {
                Text(stringResource(Res.string.review_title))
                if (state != null) {
                    Text(
                        state.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.organizer_back))
            }
        },
        actions = {
            if (state != null) {
                IconButton(onClick = onRestart, modifier = Modifier.testTag(OrganizerTestTags.REVIEW_RESTART)) {
                    Icon(Icons.Rounded.RestartAlt, stringResource(Res.string.review_restart))
                }
            }
        },
    )
}

private val DialogPreviewHeight = 140.dp

private fun Decision.key() = name.lowercase()

@Composable
private fun ApplyBar(state: ReviewState, onApply: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
            Text(
                if (state.hasWork) {
                    val freed = formatSize(state.freedBytes)
                    stringResource(Res.string.review_effect, state.deleteCount, state.moveCount, freed)
                } else {
                    stringResource(Res.string.review_nothing)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.size(8.dp))
            Button(
                onClick = onApply,
                enabled = state.hasWork,
                modifier = Modifier.fillMaxWidth().testTag(OrganizerTestTags.APPLY_BUTTON),
            ) { Text(stringResource(Res.string.review_apply)) }
        }
    }
}

@Composable
private fun ChangeDialog(
    entry: ReviewItem,
    folders: List<TargetFolder>,
    onPick: (Decision, Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.review_change_title)) },
        text = {
            // Scrolls: with many folders the options are longer than a small screen.
            Column(Modifier.verticalScroll(rememberScrollState())) {
                AsyncImage(
                    model = thumbnailModel(entry.item.path),
                    contentDescription = entry.item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(DialogPreviewHeight),
                )
                Text(entry.item.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                val decision = entry.item.decision
                Option(Icons.Rounded.Favorite, stringResource(Res.string.review_keep), decision == Decision.KEEP) {
                    onPick(Decision.KEEP, null)
                }
                Option(Icons.Rounded.Delete, stringResource(Res.string.review_delete), decision == Decision.DELETE) {
                    onPick(Decision.DELETE, null)
                }
                folders.forEach { folder ->
                    val current = decision == Decision.MOVE && entry.item.targetFolderId == folder.id
                    val label = stringResource(Res.string.review_move_to, folder.name)
                    Option(Icons.AutoMirrored.Rounded.DriveFileMove, label, current) {
                        onPick(Decision.MOVE, folder.id)
                    }
                }
                val later = stringResource(Res.string.review_undecided)
                Option(Icons.AutoMirrored.Rounded.HelpOutline, later, decision == Decision.UNDECIDED) {
                    onPick(Decision.UNDECIDED, null)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.organizer_cancel)) } },
    )
}

@Composable
private fun Option(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingContent = { Icon(icon, contentDescription = null) },
        modifier = Modifier.clickable(enabled = !selected, onClick = onClick),
        tonalElevation = if (selected) 4.dp else 0.dp,
    )
}
