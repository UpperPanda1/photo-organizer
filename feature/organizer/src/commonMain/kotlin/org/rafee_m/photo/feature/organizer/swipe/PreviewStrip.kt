package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.strip_collapse
import org.rafee_m.photo.feature.organizer.resources.strip_expand
import org.rafee_m.photo.feature.organizer.resources.strip_item
import org.rafee_m.photo.feature.organizer.resources.strip_title
import org.rafee_m.photo.feature.organizer.thumbnailModel

private const val DECIDED_ALPHA = 0.45f
private val Thumb = 44.dp

/**
 * Small thumbnails around the current photo. Decided ones are dimmed with a badge; tapping an undecided one jumps
 * to it. Thumbnails are decoded at their own small size. Collapses to a thin handle.
 */
@Composable
fun PreviewStrip(
    items: List<StripItem>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().height(if (expanded) Thumb + 8.dp else 36.dp),
    ) {
        IconButton(onClick = onToggleExpanded, modifier = Modifier.testTag(OrganizerTestTags.STRIP_HANDLE)) {
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                stringResource(if (expanded) Res.string.strip_collapse else Res.string.strip_expand),
            )
        }
        if (!expanded) {
            Text(
                stringResource(Res.string.strip_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Row
        }
        val list = rememberLazyListState()
        val current = items.indexOfFirst { it.isCurrent }
        // Keep the current item in view, a little in from the left edge.
        LaunchedEffect(items.firstOrNull()?.index, current) {
            if (current >= 0) list.animateScrollToItem((current - 2).coerceAtLeast(0))
        }
        LazyRow(
            state = list,
            contentPadding = PaddingValues(end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(items, key = { it.item.id }) { entry -> Thumbnail(entry, onJump) }
        }
    }
}

@Composable
private fun Thumbnail(entry: StripItem, onJump: (Int) -> Unit) {
    val decision = entry.item.decision
    val undecided = decision == Decision.UNDECIDED
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = if (entry.isCurrent) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .size(Thumb)
            .testTag(OrganizerTestTags.stripItem(entry.index))
            .clickable(enabled = undecided && !entry.isCurrent) { onJump(entry.index) },
    ) {
        Box {
            AsyncImage(
                model = thumbnailModel(entry.item.path),
                contentDescription = stringResource(Res.string.strip_item, entry.index + 1),
                contentScale = ContentScale.Crop,
                alpha = if (undecided) 1f else DECIDED_ALPHA,
                modifier = Modifier.fillMaxSize(),
            )
            if (!undecided) Badge(decision, Modifier.align(Alignment.BottomEnd).padding(2.dp))
        }
    }
}

@Composable
private fun Badge(decision: Decision, modifier: Modifier) {
    val (icon, color) = when (decision) {
        Decision.KEEP -> Icons.Rounded.Favorite to MaterialTheme.colorScheme.primary
        Decision.DELETE -> Icons.Rounded.Delete to MaterialTheme.colorScheme.error
        Decision.MOVE -> Icons.AutoMirrored.Rounded.DriveFileMove to MaterialTheme.colorScheme.tertiary
        Decision.UNDECIDED -> return
    }
    Surface(shape = CircleShape, color = color, modifier = modifier.size(16.dp)) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.padding(2.dp))
    }
}
