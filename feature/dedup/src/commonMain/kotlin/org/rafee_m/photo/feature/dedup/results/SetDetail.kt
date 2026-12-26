package org.rafee_m.photo.feature.dedup.results

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.designsystem.theme.mirroredShape
import org.rafee_m.photo.core.media.formatDate
import org.rafee_m.photo.core.media.formatSize
import org.rafee_m.photo.core.media.imageModel
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_accept
import org.rafee_m.photo.feature.dedup.resources.dedup_back
import org.rafee_m.photo.feature.dedup.resources.dedup_badge_edited
import org.rafee_m.photo.feature.dedup.resources.dedup_badge_identical
import org.rafee_m.photo.feature.dedup.resources.dedup_badge_keeper
import org.rafee_m.photo.feature.dedup.resources.dedup_badge_no_camera
import org.rafee_m.photo.feature.dedup.resources.dedup_badge_original
import org.rafee_m.photo.feature.dedup.resources.dedup_badge_pixels
import org.rafee_m.photo.feature.dedup.resources.dedup_badge_sharpest
import org.rafee_m.photo.feature.dedup.resources.dedup_compare
import org.rafee_m.photo.feature.dedup.resources.dedup_delete
import org.rafee_m.photo.feature.dedup.resources.dedup_delete_suggested
import org.rafee_m.photo.feature.dedup.resources.dedup_dimensions
import org.rafee_m.photo.feature.dedup.resources.dedup_done
import org.rafee_m.photo.feature.dedup.resources.dedup_done_next
import org.rafee_m.photo.feature.dedup.resources.dedup_keep
import org.rafee_m.photo.feature.dedup.resources.dedup_next_set
import org.rafee_m.photo.feature.dedup.resources.dedup_not_duplicates
import org.rafee_m.photo.feature.dedup.resources.dedup_one_stays
import org.rafee_m.photo.feature.dedup.resources.dedup_previous_set
import org.rafee_m.photo.feature.dedup.resources.dedup_set_of

private val PreviewShape = mirroredShape(large = 28.dp, small = 8.dp)
private val PreviewHeight = 300.dp
private val RowShape = RoundedCornerShape(18.dp)
private val RowThumbnail = 64.dp

/**
 * One set: a large preview of the photo tapped, every photo keeper first with its facts and a Keep / Delete pair
 * (an open suggestion reads "Delete?"; the last kept photo cannot be deleted), and the set's actions.
 * [position] and [count] place it among the sets shown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetDetail(set: SetUi, position: Int, count: Int, actions: SetDetailActions, modifier: Modifier = Modifier) {
    var shown by rememberSaveable(set.key) { mutableStateOf(set.keeper.file.path) }
    val preview = set.members.firstOrNull { it.file.path == shown } ?: set.keeper
    Scaffold(
        modifier = modifier.testTag(DedupTestTags.DETAIL),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(setTitle(set), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            stringResource(
                                Res.string.dedup_set_of,
                                stringResource(set.kind.title),
                                position + 1,
                                count
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = actions.onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.dedup_back))
                    }
                },
                actions = {
                    IconButton(
                        onClick = actions.onPrevious,
                        enabled = position > 0,
                        modifier = Modifier.testTag(DedupTestTags.DETAIL_PREVIOUS),
                    ) {
                        val label = stringResource(Res.string.dedup_previous_set)
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, label)
                    }
                    IconButton(
                        onClick = actions.onNext,
                        enabled = position < count - 1,
                        modifier = Modifier.testTag(DedupTestTags.DETAIL_NEXT),
                    ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(Res.string.dedup_next_set)) }
                },
            )
        },
        bottomBar = { DetailBar(set, last = position == count - 1, actions) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag(DedupTestTags.DETAIL_LIST),
        ) {
            item(key = "preview") {
                Preview(preview) {
                    val other = set.members.firstOrNull { it.file.path != preview.file.path } ?: return@Preview
                    val first = if (preview.isKeeper) preview else set.keeper
                    actions.onCompare(first.file.path, if (preview.isKeeper) other.file.path else preview.file.path)
                }
            }
            items(set.members, key = { it.file.path }) { member ->
                MemberRow(set, member, selected = member === preview, onShow = { shown = member.file.path }) { keep ->
                    actions.onKeep(member.file.path, keep)
                }
            }
            item(key = "note") {
                Text(
                    stringResource(Res.string.dedup_one_stays),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Preview(member: MemberUi, onCompare: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(PreviewHeight).clip(PreviewShape)) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageModel(member.file.path),
                contentDescription = member.file.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (member.isKeeper) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(stringResource(Res.string.dedup_badge_keeper), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        FilledTonalButton(
            onClick = onCompare,
            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).testTag(DedupTestTags.COMPARE),
        ) {
            Icon(Icons.Rounded.Compare, contentDescription = null, modifier = Modifier.width(18.dp))
            Text(stringResource(Res.string.dedup_compare), modifier = Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
private fun MemberRow(set: SetUi, member: MemberUi, selected: Boolean, onShow: () -> Unit, onKeep: (Boolean) -> Unit) {
    Surface(
        shape = RowShape,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier.fillMaxWidth().clickable(onClick = onShow).testTag(DedupTestTags.row(member.file.path)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(10.dp),
        ) {
            MemberThumbnail(member, modifier = Modifier.size(RowThumbnail))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    facts(member),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // A long folder loses its start: its end tells copies apart.
                Row {
                    Text(
                        storageFolder(member.file.folder),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.StartEllipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        " · ${formatDate(member.file.taken)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Badges(badges(set, member), onSelected = selected)
            }
            KeepOrDelete(member, onKeep)
        }
    }
}

/** Keep (filled while kept) over Delete (filled while marked, "Delete?" while only suggested). */
@Composable
private fun KeepOrDelete(member: MemberUi, onKeep: (Boolean) -> Unit) {
    val path = member.file.path
    val kept = Modifier.fillMaxWidth().testTag(DedupTestTags.keep(path))
        .semantics { selected = member.state == MarkState.KEEP }
    val deleted = Modifier.fillMaxWidth().testTag(DedupTestTags.delete(path))
        .semantics { selected = member.state == MarkState.DELETE }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.width(ButtonWidth)) {
        if (member.state == MarkState.KEEP) {
            Button(onClick = {}, contentPadding = ButtonPadding, modifier = kept) {
                Text(stringResource(Res.string.dedup_keep), maxLines = 1)
            }
        } else {
            OutlinedButton(
                onClick = { onKeep(true) },
                contentPadding = ButtonPadding,
                modifier = kept
            ) {
                Text(stringResource(Res.string.dedup_keep), maxLines = 1)
            }
        }
        val errorColors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
        )
        when (member.state) {
            MarkState.DELETE -> Button(
                onClick = {},
                colors = errorColors,
                contentPadding = ButtonPadding,
                modifier = deleted,
            ) { Text(stringResource(Res.string.dedup_delete), maxLines = 1) }
            MarkState.SUGGESTED -> OutlinedButton(
                onClick = { onKeep(false) },
                contentPadding = ButtonPadding,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = deleted,
            ) { Text(stringResource(Res.string.dedup_delete_suggested), maxLines = 1) }
            MarkState.KEEP -> OutlinedButton(
                onClick = { onKeep(false) },
                contentPadding = ButtonPadding,
                enabled = member.canDelete,
                modifier = deleted,
            ) { Text(stringResource(Res.string.dedup_delete), maxLines = 1) }
        }
    }
}

private val ButtonWidth = 92.dp

/** Default button padding (24 dp a side) leaves too little of [ButtonWidth] for "Delete?". */
private val ButtonPadding = PaddingValues(horizontal = 8.dp)

@Composable
private fun Badges(labels: List<StringResource>, onSelected: Boolean) {
    if (labels.isEmpty()) return
    // On the selected row (secondaryContainer) a badge of the same colour would vanish.
    val color = if (onSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.secondaryContainer
    val textColor = if (onSelected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.forEach { label ->
            Surface(shape = RoundedCornerShape(6.dp), color = color) {
                Text(
                    stringResource(label),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/** Why a photo stands out in its set: a few words, only what differs from the others. */
private fun badges(set: SetUi, member: MemberUi): List<StringResource> = buildList {
    val most = set.members.maxOf { it.file.pixels }
    if (member.file.pixels == most && set.members.count { it.file.pixels == most } < set.members.size) {
        add(Res.string.dedup_badge_pixels)
    }
    val sharpest = set.members.mapNotNull { it.sharpness }.maxOrNull()
    if (set.kind == SetKind.SCENE && member.sharpness != null && member.sharpness == sharpest) {
        add(Res.string.dedup_badge_sharpest)
    }
    when {
        member.identicalToKeeper -> add(Res.string.dedup_badge_identical)
        member.editedCopy -> add(Res.string.dedup_badge_edited)
        member.file.dateTaken != null && set.members.any { it.file.dateTaken == null } -> add(
            Res.string.dedup_badge_original
        )
        member.file.dateTaken == null -> add(Res.string.dedup_badge_no_camera)
    }
}

/** "4032 × 3024 · 3.1 MB · JPG" (dimensions when known). */
@Composable
private fun facts(member: MemberUi): String {
    val file = member.file
    val dimensions = if (file.width > 0 && file.height > 0) {
        stringResource(Res.string.dedup_dimensions, file.width, file.height) + " · "
    } else {
        ""
    }
    return dimensions + formatSize(file.sizeBytes) + " · " + file.name.substringAfterLast('.', "").uppercase()
}

@Composable
private fun DetailBar(set: SetUi, last: Boolean, actions: SetDetailActions) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (set.kind != SetKind.EXACT) {
                    TextButton(
                        onClick = actions.onNotDuplicates,
                        modifier = Modifier.weight(1f).testTag(DedupTestTags.NOT_DUPLICATES),
                    ) { FittedLabel(stringResource(Res.string.dedup_not_duplicates)) }
                }
                OutlinedButton(
                    onClick = actions.onAccept,
                    enabled = set.openSuggestions > 0,
                    modifier = Modifier.weight(1f).testTag(DedupTestTags.ACCEPT),
                ) { FittedLabel(stringResource(Res.string.dedup_accept)) }
            }
            Button(
                onClick = if (last) actions.onClose else actions.onNext,
                modifier = Modifier.fillMaxWidth().testTag(DedupTestTags.DONE_NEXT),
            ) { Text(stringResource(if (last) Res.string.dedup_done else Res.string.dedup_done_next)) }
        }
    }
}

/** Internal storage of any user, or a memory card (`/storage/1A2B-3C4D`), followed by a folder in it. */
private val StorageRoot = Regex("^/storage/(emulated/\\d+|[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4})/")

/** A folder as Android shows it, from the storage root ("WhatsApp/Media/Sent"); other paths stay whole. */
internal fun storageFolder(folder: String): String = folder.replaceFirst(StorageRoot, "")
