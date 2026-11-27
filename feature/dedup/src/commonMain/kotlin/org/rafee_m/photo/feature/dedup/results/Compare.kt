package org.rafee_m.photo.feature.dedup.results

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.media.Zoom
import org.rafee_m.photo.core.media.formatDate
import org.rafee_m.photo.core.media.formatSize
import org.rafee_m.photo.core.media.imageModel
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_close
import org.rafee_m.photo.feature.dedup.resources.dedup_compare
import org.rafee_m.photo.feature.dedup.resources.dedup_compare_hint
import org.rafee_m.photo.feature.dedup.resources.dedup_keep_a
import org.rafee_m.photo.feature.dedup.resources.dedup_keep_b
import org.rafee_m.photo.feature.dedup.resources.dedup_keep_both

private val PhotoShape = RoundedCornerShape(20.dp)

/**
 * Two photos of a set, one above the other: zooming either zooms both the same way (one shared [Zoom]), so details
 * can be compared. Keep A, Keep both or Keep B, then back to the set.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Compare(
    a: MemberUi,
    b: MemberUi,
    onClose: () -> Unit,
    onKeepA: () -> Unit,
    onKeepBoth: () -> Unit,
    onKeepB: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var zoom by remember(a.file.path, b.file.path) { mutableStateOf(Zoom()) }
    Scaffold(
        modifier = modifier.testTag(DedupTestTags.COMPARE_SCREEN),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(Res.string.dedup_compare))
                        Text(
                            stringResource(Res.string.dedup_compare_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.dedup_close))
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                ) {
                    Button(onClick = onKeepA, modifier = Modifier.weight(1f).testTag(DedupTestTags.KEEP_A)) {
                        Text(stringResource(Res.string.dedup_keep_a), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onKeepBoth,
                        modifier = Modifier.weight(1f).testTag(DedupTestTags.KEEP_BOTH)
                    ) {
                        Text(stringResource(Res.string.dedup_keep_both), maxLines = 1)
                    }
                    OutlinedButton(onClick = onKeepB, modifier = Modifier.weight(1f).testTag(DedupTestTags.KEEP_B)) {
                        Text(stringResource(Res.string.dedup_keep_b), maxLines = 1)
                    }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ComparedPhoto("A", a, zoom) { zoom = it }
            ComparedPhoto("B", b, zoom) { zoom = it }
        }
    }
}

@Composable
private fun ColumnScope.ComparedPhoto(label: String, member: MemberUi, zoom: Zoom, onZoom: (Zoom) -> Unit) {
    // The gesture handler runs once and keeps what it captured: it reads the current zoom through these.
    val current by rememberUpdatedState(zoom)
    val report by rememberUpdatedState(onZoom)
    Surface(
        shape = PhotoShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth().weight(1f),
    ) {
        Box(
            Modifier.fillMaxSize().clipToBounds().pointerInput(Unit) {
                detectTransformGestures { centroid, pan, factor, _ ->
                    val screen = Size(size.width.toFloat(), size.height.toFloat())
                    val centre = Offset(screen.width / 2, screen.height / 2)
                    report(current.transformed(centroid - centre, pan, factor, screen, screen))
                }
            },
        ) {
            AsyncImage(
                model = imageModel(member.file.path),
                contentDescription = member.file.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    // Drawn on the graphics layer: zooming costs no recomposition per frame.
                    scaleX = zoom.scale
                    scaleY = zoom.scale
                    translationX = zoom.offset.x
                    translationY = zoom.offset.y
                },
            )
        }
    }
    Text(
        "$label · ${formatSize(member.file.sizeBytes)} · ${formatDate(member.file.taken)} · " +
            member.file.folder.substringAfterLast('/'),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
