package org.rafee_m.photo.feature.organizer.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.picker_internal_storage
import org.rafee_m.photo.feature.organizer.resources.picker_remove
import org.rafee_m.photo.feature.organizer.resources.picker_sd_card
import org.rafee_m.photo.feature.organizer.resources.picker_selected_count

// The pieces both storage browsers share: the photo picker (what to sort) and the folder picker (where to sort to).

/** The storage roots (internal storage, SD cards); tapping one opens it. */
@Composable
internal fun StorageRootList(roots: List<StorageRoot>, onOpenRoot: (StorageRoot) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(roots, key = { it.path }) { root ->
            ListItem(
                headlineContent = {
                    Text(
                        when {
                            !root.removable -> stringResource(Res.string.picker_internal_storage)
                            root.label.isNotBlank() -> root.label
                            else -> stringResource(Res.string.picker_sd_card)
                        },
                    )
                },
                supportingContent = { Text(root.path) },
                leadingContent = {
                    Icon(if (root.removable) Icons.Rounded.SdCard else Icons.Rounded.PhoneAndroid, null)
                },
                trailingContent = { Icon(Icons.Rounded.ChevronRight, null) },
                modifier = Modifier.clickable { onOpenRoot(root) }.testTag(OrganizerTestTags.PICKER_ROW),
            )
        }
    }
}

/** The path from the root to the open folder; each part opens that folder (-1 = the root). */
@Composable
internal fun Breadcrumb(trail: List<String>, onOpenTrail: (Int) -> Unit, modifier: Modifier = Modifier) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item { TextButton(onClick = { onOpenTrail(-1) }) { Icon(Icons.Rounded.PhoneAndroid, null) } }
        itemsIndexed(trail) { index, name ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { onOpenTrail(index) }) { Text(name, maxLines = 1) }
            }
        }
    }
}

/** A spinner that appears only if loading takes a noticeable time, so quick folders do not flash it. */
@Composable
internal fun DelayedProgress() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(PROGRESS_DELAY_MILLIS)
        visible = true
    }
    if (visible) CircularProgressIndicator()
}

private const val PROGRESS_DELAY_MILLIS = 150L

/** "N selected" and a chip per chosen item ([key] to its name); a chip's tap removes it. */
@Composable
internal fun <T> SelectedChips(items: List<T>, key: (T) -> String, name: (T) -> String, onRemove: (T) -> Unit) {
    Column {
        Text(
            stringResource(Res.string.picker_selected_count, items.size),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items, key = key) { item ->
                InputChip(
                    selected = true,
                    onClick = { onRemove(item) },
                    label = { Text(name(item), maxLines = 1) },
                    trailingIcon = {
                        Icon(
                            Icons.Rounded.Close,
                            stringResource(Res.string.picker_remove, name(item)),
                            Modifier.size(18.dp),
                        )
                    },
                )
            }
        }
    }
}
