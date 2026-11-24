package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.strip_collapse
import org.rafee_m.photo.feature.organizer.resources.strip_expand
import org.rafee_m.photo.feature.organizer.resources.strip_item
import org.rafee_m.photo.feature.organizer.resources.strip_title
import org.rafee_m.photo.feature.organizer.thumbnailModel

private const val DECIDED_ALPHA = 0.45f
private const val NUMBER_SCRIM_ALPHA = 0.55f
private val ThumbShape = RoundedCornerShape(12.dp)
private val NumberShape = RoundedCornerShape(percent = 50)

/**
 * Small thumbnails around the current photo, each with its place in the session (1, 2, ...) in a small corner label
 * ([SwiperConfig.stripNumbers]). Decided ones are dimmed with a badge. Tapping any but the current one shows it on the
 * card: an undecided one to decide now, a decided one to change its decision.
 * Thumbnails are decoded at their own small size ([SwiperConfig.stripThumbnailDp]). Collapses to a thin handle.
 */
@Composable
fun PreviewStrip(
    items: List<StripItem>,
    expanded: Boolean,
    config: SwiperConfig,
    onToggleExpanded: () -> Unit,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val thumb = config.stripThumbnailDp.dp
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().height(if (expanded) thumb + 12.dp else 36.dp),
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
        // Keep the current item in view, a little in from the left edge; with none (session finished), the end.
        LaunchedEffect(items.firstOrNull()?.index, current) {
            val target = if (current >= 0) current - 2 else items.lastIndex
            list.animateScrollToItem(target.coerceAtLeast(0))
        }
        LazyRow(
            state = list,
            contentPadding = PaddingValues(end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(items, key = { it.item.id }) { entry -> Thumbnail(entry, thumb, config.stripNumbers, onJump) }
        }
    }
}

@Composable
private fun Thumbnail(entry: StripItem, size: Dp, showNumber: Boolean, onJump: (Int) -> Unit) {
    val decision = entry.item.decision
    val undecided = decision == Decision.UNDECIDED
    Surface(
        shape = ThumbShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = if (entry.isCurrent) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .size(size)
            .testTag(OrganizerTestTags.stripItem(entry.index))
            .clickable(enabled = !entry.isCurrent) { onJump(entry.index) },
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
            if (showNumber) Number(entry.index, Modifier.align(Alignment.TopEnd).padding(3.dp))
        }
    }
}

/** The item's place in the session, 1-based, in a small pill inside the thumbnail's top-right corner. */
@Composable
private fun Number(index: Int, modifier: Modifier) {
    Text(
        (index + 1).toString(),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
        color = Color.White,
        maxLines = 1,
        modifier = modifier
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = NUMBER_SCRIM_ALPHA), NumberShape)
            .padding(horizontal = 4.dp)
            .testTag(OrganizerTestTags.stripNumber(index)),
    )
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
