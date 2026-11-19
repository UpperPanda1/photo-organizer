package org.rafee_m.photo.feature.organizer.review

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayCircle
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.theme.folderAccent
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.formatSize
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.organizer_back
import org.rafee_m.photo.feature.organizer.resources.organizer_cancel
import org.rafee_m.photo.feature.organizer.resources.review_apply
import org.rafee_m.photo.feature.organizer.resources.review_change_title
import org.rafee_m.photo.feature.organizer.resources.review_collapse
import org.rafee_m.photo.feature.organizer.resources.review_delete
import org.rafee_m.photo.feature.organizer.resources.review_effect
import org.rafee_m.photo.feature.organizer.resources.review_expand
import org.rafee_m.photo.feature.organizer.resources.review_keep
import org.rafee_m.photo.feature.organizer.resources.review_move_to
import org.rafee_m.photo.feature.organizer.resources.review_nothing
import org.rafee_m.photo.feature.organizer.resources.review_section_delete
import org.rafee_m.photo.feature.organizer.resources.review_section_keep
import org.rafee_m.photo.feature.organizer.resources.review_section_move
import org.rafee_m.photo.feature.organizer.resources.review_section_move_unknown
import org.rafee_m.photo.feature.organizer.resources.review_section_summary
import org.rafee_m.photo.feature.organizer.resources.review_section_undecided
import org.rafee_m.photo.feature.organizer.resources.review_title
import org.rafee_m.photo.feature.organizer.resources.review_undecided
import org.rafee_m.photo.feature.organizer.resources.swipe_missing
import org.rafee_m.photo.feature.organizer.thumbnailModel

/** Stable key of a section, for its collapsed state and test tag. */
internal fun ReviewSection.key(): String = folder?.let { "move_${it.id}" } ?: decision.name.lowercase()

/**
 * Every decision of the session, grouped (delete, move per folder, keep, undecided) with counts and sizes, as a
 * thumbnail grid. Tap a thumbnail to change its decision. One primary Apply button shows what applying will do.
 * Apply asks for confirmation, then shows progress (can be stopped) and the result with any failures.
 * Stateless apart from which sections are open.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
) {
    var confirming by remember { mutableStateOf(false) }
    val state = (screen as? ReviewScreenState.Ready)?.state
    // Keep and undecided can be thousands of photos: closed until asked for.
    var collapsed by rememberSaveable { mutableStateOf(setOf(Decision.KEEP.key(), Decision.UNDECIDED.key())) }
    var changing by remember { mutableStateOf<ReviewItem?>(null) }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(Res.string.review_title))
                        if (state != null) {
                            Text(
                                state.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.organizer_back))
                    }
                },
            )
        },
        bottomBar = { if (state != null) ApplyBar(state) { confirming = true } },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (screen) {
                ReviewScreenState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                ReviewScreenState.Missing ->
                    Text(stringResource(Res.string.swipe_missing), Modifier.align(Alignment.Center))
                is ReviewScreenState.Ready -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(ThumbnailSize),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    screen.state.sections.forEach { section ->
                        val key = section.key()
                        val open = key !in collapsed
                        item(key = "header_$key", span = { GridItemSpan(maxLineSpan) }, contentType = CONTENT_HEADER) {
                            SectionHeader(section, open) {
                                collapsed = if (open) collapsed + key else collapsed - key
                            }
                        }
                        if (open) {
                            items(section.items, key = { it.item.id }, contentType = { CONTENT_THUMBNAIL }) { entry ->
                                Thumbnail(entry) { changing = entry }
                            }
                        }
                    }
                }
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

// Lazy-grid content types: rows of the same type reuse each other's composition while scrolling.
private const val CONTENT_HEADER = "header"
private const val CONTENT_THUMBNAIL = "thumbnail"

/** Minimum thumbnail width: four per row on a typical phone. */
private val ThumbnailSize = 84.dp
private val DialogPreviewHeight = 140.dp

private fun Decision.key() = name.lowercase()

@Composable
private fun SectionHeader(section: ReviewSection, open: Boolean, onToggle: () -> Unit) {
    val (icon, color) = decisionLook(section.decision, section.folder)
    val title = when {
        section.decision == Decision.DELETE -> stringResource(Res.string.review_section_delete)
        section.decision == Decision.KEEP -> stringResource(Res.string.review_section_keep)
        section.decision == Decision.UNDECIDED -> stringResource(Res.string.review_section_undecided)
        section.folder != null -> stringResource(Res.string.review_section_move, section.folder.name)
        else -> stringResource(Res.string.review_section_move_unknown)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(top = 16.dp, bottom = 6.dp)
            .testTag(OrganizerTestTags.reviewSection(section.key())),
    ) {
        Surface(shape = CircleShape, color = color, modifier = Modifier.size(28.dp)) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.padding(5.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(Res.string.review_section_summary, section.items.size, formatSize(section.bytes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            stringResource(if (open) Res.string.review_collapse else Res.string.review_expand),
        )
    }
}

/** Icon and colour for a decision (a move takes its folder's colour). */
@Composable
private fun decisionLook(decision: Decision, folder: TargetFolder?): Pair<ImageVector, Color> = when (decision) {
    Decision.DELETE -> Icons.Rounded.Delete to MaterialTheme.colorScheme.error
    Decision.MOVE -> {
        val color = folder?.let { folderAccent(it.colorIndex) } ?: MaterialTheme.colorScheme.tertiary
        Icons.AutoMirrored.Rounded.DriveFileMove to color
    }
    Decision.KEEP -> Icons.Rounded.Favorite to MaterialTheme.colorScheme.primary
    Decision.UNDECIDED -> Icons.AutoMirrored.Rounded.HelpOutline to MaterialTheme.colorScheme.outline
}

@Composable
private fun Thumbnail(entry: ReviewItem, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier
            .aspectRatio(1f)
            .clickable(onClick = onClick)
            .testTag(OrganizerTestTags.reviewItem(entry.index)),
    ) {
        Box {
            // Decoded at thumbnail size; the grid is lazy, so only visible ones are loaded.
            AsyncImage(
                model = thumbnailModel(entry.item.path),
                contentDescription = entry.item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (entry.item.type == MediaType.VIDEO) {
                Icon(
                    Icons.Rounded.PlayCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.align(Alignment.Center).size(28.dp),
                )
            }
        }
    }
}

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
