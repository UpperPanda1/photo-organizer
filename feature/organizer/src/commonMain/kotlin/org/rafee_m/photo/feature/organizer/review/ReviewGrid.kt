package org.rafee_m.photo.feature.organizer.review

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.theme.folderAccent
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.formatSize
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.review_collapse
import org.rafee_m.photo.feature.organizer.resources.review_expand
import org.rafee_m.photo.feature.organizer.resources.review_section_delete
import org.rafee_m.photo.feature.organizer.resources.review_section_keep
import org.rafee_m.photo.feature.organizer.resources.review_section_move
import org.rafee_m.photo.feature.organizer.resources.review_section_move_unknown
import org.rafee_m.photo.feature.organizer.resources.review_section_summary
import org.rafee_m.photo.feature.organizer.resources.review_section_summary_sorted
import org.rafee_m.photo.feature.organizer.resources.review_section_undecided
import org.rafee_m.photo.feature.organizer.resources.review_select
import org.rafee_m.photo.feature.organizer.resources.review_select_group
import org.rafee_m.photo.feature.organizer.resources.review_sort
import org.rafee_m.photo.feature.organizer.resources.review_sort_session
import org.rafee_m.photo.feature.organizer.thumbnailModel

/** The sections, each a full-width header followed by its thumbnails while open ([collapsed] holds closed keys). */
@Composable
internal fun ReviewGrid(
    sections: List<ReviewSection>,
    collapsed: Set<String>,
    onToggleSection: (String) -> Unit,
    onItem: (ReviewItem) -> Unit,
    onSort: (key: String, SortChoice?) -> Unit,
    selection: ReviewSelection?,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(ThumbnailSize),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        sections.forEach { section ->
            val key = section.key()
            val open = key !in collapsed
            item(key = "header_$key", span = { GridItemSpan(maxLineSpan) }, contentType = CONTENT_HEADER) {
                SectionHeader(
                    section = section,
                    open = open,
                    onToggle = { onToggleSection(key) },
                    onSort = { onSort(key, it) },
                    selection = selection,
                )
            }
            if (open) {
                items(section.items, key = { it.item.id }, contentType = { CONTENT_THUMBNAIL }) { entry ->
                    val id = entry.item.id
                    Thumbnail(
                        entry = entry,
                        selecting = selection?.active == true,
                        selected = selection != null && id in selection.ids,
                        // Selecting: a tap adds or removes; otherwise it opens the photo's decision.
                        onClick = { if (selection?.active == true) selection.onToggle(id) else onItem(entry) },
                        onLongClick = selection?.let { { it.onToggle(id) } },
                    )
                }
            }
        }
    }
}

// Lazy-grid content types: rows of the same type reuse each other's composition while scrolling.
private const val CONTENT_HEADER = "header"
private const val CONTENT_THUMBNAIL = "thumbnail"

/** A selected thumbnail: its outline, and how faded the photo is under the check. */
private val SelectedBorder = 3.dp
private const val SELECTED_ALPHA = 0.7f
private const val MARK_BACKDROP_ALPHA = 0.4f

/** Minimum thumbnail width: four per row on a typical phone. */
private val ThumbnailSize = 84.dp

@Composable
private fun SectionHeader(
    section: ReviewSection,
    open: Boolean,
    onToggle: () -> Unit,
    onSort: (SortChoice?) -> Unit,
    selection: ReviewSelection?,
) {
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
                // A group in its own order says which, so the order is clear even while it is closed.
                section.sort?.let { sort ->
                    stringResource(
                        Res.string.review_section_summary_sorted,
                        section.items.size,
                        formatSize(section.bytes),
                        stringResource(sort.label),
                    )
                } ?: stringResource(Res.string.review_section_summary, section.items.size, formatSize(section.bytes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selection != null && selection.active) SelectAllBox(section, selection)
        SectionSortMenu(section, onSort)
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

/**
 * One photo of a group. While selecting it shows a check (selected) or an empty circle; a long press selects it
 * ([onLongClick] null: no batch selection).
 */
@Composable
private fun Thumbnail(
    entry: ReviewItem,
    selecting: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val selectLabel = stringResource(Res.string.review_select)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = if (selected) BorderStroke(SelectedBorder, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .aspectRatio(1f)
            .combinedClickable(onLongClickLabel = selectLabel, onLongClick = onLongClick, onClick = onClick)
            .then(if (selecting) Modifier.semantics { this.selected = selected } else Modifier)
            .testTag(OrganizerTestTags.reviewItem(entry.index)),
    ) {
        Box {
            // Decoded at thumbnail size; the grid is lazy, so only visible ones are loaded.
            AsyncImage(
                model = thumbnailModel(entry.item.path),
                contentDescription = entry.item.name,
                contentScale = ContentScale.Crop,
                alpha = if (selected) SELECTED_ALPHA else 1f,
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
            if (selecting) {
                Icon(
                    if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = MARK_BACKDROP_ALPHA), CircleShape),
                )
            }
        }
    }
}

/** While selecting: one box for the whole group (also while it is closed): all, some or none of it selected. */
@Composable
private fun SelectAllBox(section: ReviewSection, selection: ReviewSelection) {
    val ids = section.items.map { it.item.id }
    val count = ids.count { it in selection.ids }
    val state = when (count) {
        0 -> ToggleableState.Off
        ids.size -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    val label = stringResource(Res.string.review_select_group)
    TriStateCheckbox(
        state = state,
        onClick = { selection.onSetAll(ids, state != ToggleableState.On) },
        modifier = Modifier.testTag(OrganizerTestTags.reviewSelectAll(section.key())).semantics {
            contentDescription = label
        },
    )
}

/** The section's own order: the session's order, or any choice but random (it means nothing in a review). */
@Composable
private fun SectionSortMenu(section: ReviewSection, onSort: (SortChoice?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { open = true },
            modifier = Modifier.testTag(OrganizerTestTags.reviewSort(section.key())),
        ) {
            Icon(Icons.AutoMirrored.Rounded.Sort, stringResource(Res.string.review_sort))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val choices = listOf(null) + SortChoice.entries.filter { it != SortChoice.RANDOM }
            choices.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(stringResource(choice?.label ?: Res.string.review_sort_session)) },
                    onClick = {
                        open = false
                        onSort(choice)
                    },
                    leadingIcon = if (choice == section.sort) ({ Icon(Icons.Rounded.Check, null) }) else null,
                )
            }
        }
    }
}
