package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.TrayPosition
import org.rafee_m.photo.feature.organizer.folders.FolderTray
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.swipe_close
import org.rafee_m.photo.feature.organizer.resources.swipe_delete
import org.rafee_m.photo.feature.organizer.resources.swipe_deleted
import org.rafee_m.photo.feature.organizer.resources.swipe_done_body
import org.rafee_m.photo.feature.organizer.resources.swipe_done_title
import org.rafee_m.photo.feature.organizer.resources.swipe_keep
import org.rafee_m.photo.feature.organizer.resources.swipe_kept
import org.rafee_m.photo.feature.organizer.resources.swipe_left
import org.rafee_m.photo.feature.organizer.resources.swipe_missing
import org.rafee_m.photo.feature.organizer.resources.swipe_moved
import org.rafee_m.photo.feature.organizer.resources.swipe_review
import org.rafee_m.photo.feature.organizer.resources.swipe_review_apply
import org.rafee_m.photo.feature.organizer.resources.swipe_skip
import org.rafee_m.photo.feature.organizer.resources.swipe_sort
import org.rafee_m.photo.feature.organizer.resources.swipe_undo

/**
 * The swipe screen: compact top bar with the counts, a one-line progress bar, the card deck taking all remaining
 * height, and one row of icon buttons doing the same as the four swipe directions. Stateless.
 * [onOutcome] receives every decision, whether from a swipe or a button. With [video], video cards can be played
 * in place and full screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeScreen(
    screen: SwipeScreenState,
    config: SwiperConfig,
    deck: DeckState,
    onOutcome: (SwipeOutcome) -> Unit,
    onClose: () -> Unit,
    onOpenReview: () -> Unit,
    modifier: Modifier = Modifier,
    tray: TrayUi? = null,
    onMove: (Long) -> Unit = {},
    strip: StripUi? = null,
    onSort: ((SortChoice) -> Unit)? = null,
    video: VideoState? = null,
) {
    val state = (screen as? SwipeScreenState.Ready)?.state
    val fullScreen = video?.fullScreen == true
    Box(modifier) {
        Scaffold(
            // Hidden from TalkBack while the full-screen video covers it.
            modifier = if (fullScreen) Modifier.clearAndSetSemantics {} else Modifier,
            topBar = {
                TopAppBar(
                    title = { if (state != null) TitleWithCounts(state) },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, stringResource(Res.string.swipe_close))
                        }
                    },
                    actions = {
                        if (state != null && onSort != null) SortAction(state.sort, onSort)
                        if (state != null) {
                            IconButton(
                                onClick = onOpenReview,
                                modifier = Modifier.testTag(OrganizerTestTags.REVIEW_BUTTON),
                            ) {
                                Icon(Icons.Rounded.Checklist, stringResource(Res.string.swipe_review))
                            }
                        }
                    },
                )
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                when {
                    screen is SwipeScreenState.Loading -> Centered { CircularProgressIndicator() }
                    screen is SwipeScreenState.Missing -> Centered { Text(stringResource(Res.string.swipe_missing)) }
                    state != null -> {
                        LinearProgressIndicator(
                            progress = { if (state.total == 0) 1f else 1f - state.undecided.toFloat() / state.total },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        )
                        val current = state.current
                        if (current == null) {
                            Finished(onOpenReview)
                        } else {
                            if (strip != null) {
                                PreviewStrip(state.strip, strip.expanded, config, strip.onToggleExpanded, strip.onJump)
                            }
                            TrayAndDeck(state, current, config, deck, tray, onOutcome, onMove, video)
                            ActionRow(deck, state.canUndo, state.canSkip, onOutcome)
                        }
                    }
                }
            }
        }
        if (fullScreen) FullScreenVideo(video)
    }
}

/** The deck taking the remaining height, with the folder tray above or below it ([SwiperConfig.trayPosition]). */
@Suppress("LongParameterList") // The deck's inputs, passed through.
@Composable
private fun ColumnScope.TrayAndDeck(
    state: SwipeState,
    current: SessionItem,
    config: SwiperConfig,
    deck: DeckState,
    tray: TrayUi?,
    onOutcome: (SwipeOutcome) -> Unit,
    onMove: (Long) -> Unit,
    video: VideoState?,
) {
    if (tray != null && config.trayPosition == TrayPosition.TOP) Tray(tray, config)
    SwipeDeck(
        current = current,
        next = state.upcoming.firstOrNull(),
        deck = deck,
        config = config,
        canSkip = state.canSkip,
        onOutcome = onOutcome,
        // Drawn over its neighbours, so a dragged card stays on top of the tray on either side.
        modifier = Modifier.weight(1f).zIndex(1f),
        targets = tray?.targets,
        onMove = onMove,
        video = video,
    )
    if (tray != null && config.trayPosition == TrayPosition.BOTTOM) Tray(tray, config)
}

@Composable
private fun Tray(tray: TrayUi, config: SwiperConfig) {
    FolderTray(
        folders = tray.folders,
        style = tray.style,
        expanded = tray.expanded,
        config = config,
        targets = tray.targets,
        onFolder = tray.onFolder,
        onAdd = tray.onAdd,
        onToggleExpanded = tray.onToggleExpanded,
        onToggleStyle = tray.onToggleStyle,
        onRemove = tray.onRemove,
        onReorder = tray.onReorder,
    )
}

/** Preview strip state and callbacks; null in [SwipeScreen] hides the strip. */
class StripUi(val expanded: Boolean, val onToggleExpanded: () -> Unit, val onJump: (Int) -> Unit)

/** Top-bar button to change the order of the photos not yet decided. */
@Composable
private fun SortAction(current: SortChoice, onSort: (SortChoice) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.testTag(OrganizerTestTags.SWIPE_SORT)) {
            Icon(Icons.AutoMirrored.Rounded.Sort, stringResource(Res.string.swipe_sort))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortChoice.entries.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(stringResource(choice.label)) },
                    onClick = {
                        open = false
                        onSort(choice)
                    },
                    leadingIcon = if (choice == current) ({ Icon(Icons.Rounded.Check, null) }) else null,
                )
            }
        }
    }
}

@Composable
private fun TitleWithCounts(state: SwipeState) {
    Column {
        Text(state.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(Res.string.swipe_left, state.undecided),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val colors = MaterialTheme.colorScheme
            Count(Icons.Rounded.Favorite, state.kept, stringResource(Res.string.swipe_kept), colors.primary)
            Count(Icons.Rounded.Delete, state.deleted, stringResource(Res.string.swipe_deleted), colors.error)
            if (state.moved > 0) {
                Count(
                    Icons.AutoMirrored.Rounded.DriveFileMove,
                    state.moved,
                    stringResource(Res.string.swipe_moved),
                    MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun Count(icon: ImageVector, count: Int, label: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
        Text(
            " $count",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Delete, undo, skip, keep: the same as the swipe directions, for one-handed tapping and accessibility. */
@Composable
private fun ActionRow(deck: DeckState, canUndo: Boolean, canSkip: Boolean, onOutcome: (SwipeOutcome) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 8.dp),
    ) {
        ActionButton(
            Icons.Rounded.Delete,
            stringResource(Res.string.swipe_delete),
            OrganizerTestTags.DELETE_BUTTON,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        ) { deck.play(SwipeOutcome.DELETE, onOutcome) }
        ActionButton(
            Icons.AutoMirrored.Rounded.Undo,
            stringResource(Res.string.swipe_undo),
            OrganizerTestTags.UNDO_BUTTON,
            enabled = canUndo,
        ) { onOutcome(SwipeOutcome.UNDO) }
        ActionButton(
            Icons.Rounded.SkipNext,
            stringResource(Res.string.swipe_skip),
            OrganizerTestTags.SKIP_BUTTON,
            enabled = canSkip,
        ) { deck.play(SwipeOutcome.SKIP, onOutcome) }
        ActionButton(
            Icons.Rounded.Favorite,
            stringResource(Res.string.swipe_keep),
            OrganizerTestTags.KEEP_BUTTON,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        ) { deck.play(SwipeOutcome.KEEP, onOutcome) }
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    tag: String,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = container, contentColor = content),
        modifier = Modifier.size(56.dp).testTag(tag),
    ) {
        Icon(icon, contentDescription = label)
    }
}

@Composable
private fun Finished(onOpenReview: () -> Unit) {
    Centered {
        Icon(Icons.Rounded.DoneAll, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(Res.string.swipe_done_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.swipe_done_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onOpenReview) { Text(stringResource(Res.string.swipe_review_apply)) }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}
