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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
                )
            }
            if (open) {
                items(section.items, key = { it.item.id }, contentType = { CONTENT_THUMBNAIL }) { entry ->
                    Thumbnail(entry) { onItem(entry) }
                }
            }
        }
    }
}

// Lazy-grid content types: rows of the same type reuse each other's composition while scrolling.
private const val CONTENT_HEADER = "header"
private const val CONTENT_THUMBNAIL = "thumbnail"

/** Minimum thumbnail width: four per row on a typical phone. */
private val ThumbnailSize = 84.dp

@Composable
private fun SectionHeader(
    section: ReviewSection,
    open: Boolean,
    onToggle: () -> Unit,
    onSort: (SortChoice?) -> Unit,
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
