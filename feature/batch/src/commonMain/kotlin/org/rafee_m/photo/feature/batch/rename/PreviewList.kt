package org.rafee_m.photo.feature.batch.rename

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.batch.RenameItem
import org.rafee_m.photo.core.batch.RenameOrder
import org.rafee_m.photo.core.designsystem.component.SectionBarLayout
import org.rafee_m.photo.core.media.thumbnailModel
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.rename_becomes
import org.rafee_m.photo.feature.batch.resources.rename_keeps_name
import org.rafee_m.photo.feature.batch.resources.rename_order
import org.rafee_m.photo.feature.batch.resources.rename_preview
import org.rafee_m.photo.feature.batch.resources.rename_to_check
import org.rafee_m.photo.feature.batch.resources.rename_with_it

private val ThumbnailSize = 48.dp
private val ThumbnailShape = RoundedCornerShape(8.dp)

/** The preview's title with the order right above the list it orders, and a filter for files with a note. */
@Composable
internal fun PreviewHeader(
    order: RenameOrder,
    onOrder: (RenameOrder) -> Unit,
    noted: Int,
    onlyNoted: Boolean,
    onOnlyNoted: (Boolean) -> Unit,
) {
    Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp)) {
        SectionBarLayout(
            title = {
                Text(
                    stringResource(Res.string.rename_preview),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
            },
            actions = { OrderButton(order, onOrder) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (noted > 0) {
            FilterChip(
                selected = onlyNoted,
                onClick = { onOnlyNoted(!onlyNoted) },
                label = { Text(stringResource(Res.string.rename_to_check, noted)) },
                leadingIcon = {
                    Icon(if (onlyNoted) Icons.Rounded.Check else Icons.Rounded.Info, null, Modifier.size(18.dp))
                },
                modifier = Modifier.testTag(BatchTestTags.TO_CHECK),
            )
        }
    }
}

/** Who gets the first number, and the order of the preview. */
@Composable
private fun OrderButton(order: RenameOrder, onOrder: (RenameOrder) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }, modifier = Modifier.testTag(BatchTestTags.ORDER)) {
            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, Modifier.size(18.dp))
            Text(
                stringResource(Res.string.rename_order, stringResource(order.label)),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Orders.forEach { choice ->
                val isCurrent = choice.by == order.by && choice.ascending == order.ascending
                DropdownMenuItem(
                    text = { Text(stringResource(choice.label)) },
                    onClick = {
                        open = false
                        onOrder(choice)
                    },
                    leadingIcon = if (isCurrent) ({ Icon(Icons.Rounded.Check, null) }) else null,
                )
            }
        }
    }
}

/**
 * One file: its picture, the old name (with [showFolder] also where it is, as names repeat between folders), the new
 * one, what follows it and what the user should know.
 */
@Composable
internal fun PreviewRow(item: RenameItem, showFolder: Boolean, modifier: Modifier = Modifier) {
    val isRenamed = item.newName != item.file.name
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(BatchTestTags.PREVIEW_ROW),
    ) {
        AsyncImage(
            model = thumbnailModel(item.file.path),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(ThumbnailSize)
                .clip(ThumbnailShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Column(Modifier.weight(1f)) {
            val folder = if (showFolder) item.file.folderName else null
            Small(if (folder == null) item.file.name else "${item.file.name} · $folder")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isRenamed) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        stringResource(Res.string.rename_becomes),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 3.dp).size(18.dp),
                    )
                    Text(item.newName, style = MaterialTheme.typography.bodyLarge)
                } else {
                    Text(
                        stringResource(Res.string.rename_keeps_name),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (item.followers.isNotEmpty()) {
                Small(stringResource(Res.string.rename_with_it, item.followers.joinToString { (_, new) -> new }))
            }
            item.notes.forEach { Small(stringResource(it.label), MaterialTheme.colorScheme.tertiary) }
        }
    }
}

@Composable
private fun Small(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color)
}
