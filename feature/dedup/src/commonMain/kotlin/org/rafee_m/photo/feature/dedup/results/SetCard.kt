package org.rafee_m.photo.feature.dedup.results

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.designsystem.theme.mirroredShape
import org.rafee_m.photo.core.media.formatDate
import org.rafee_m.photo.core.media.formatSize
import org.rafee_m.photo.core.media.thumbnailModel
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_keep_badge
import org.rafee_m.photo.feature.dedup.resources.dedup_minutes
import org.rafee_m.photo.feature.dedup.resources.dedup_more_photos
import org.rafee_m.photo.feature.dedup.resources.dedup_reason_exact
import org.rafee_m.photo.feature.dedup.resources.dedup_reason_scene
import org.rafee_m.photo.feature.dedup.resources.dedup_reason_similar
import org.rafee_m.photo.feature.dedup.resources.dedup_reason_similar_edited
import org.rafee_m.photo.feature.dedup.resources.dedup_seconds
import org.rafee_m.photo.feature.dedup.resources.dedup_up_to

/** The family's list card (session lists, the set's preview). */
private val SetCardShape = mirroredShape(large = 28.dp, small = 8.dp)
private val ThumbnailGap = 8.dp
private val ThumbnailShape = RoundedCornerShape(12.dp)
private val BadgeSize = 22.dp
private const val SHOWN_THUMBNAILS = 4

/** Nearly opaque: a dashed outline reads as dashed only on a calm backdrop, whatever the photo. */
private const val SUGGESTED_BACKDROP_ALPHA = 0.85f

private const val MORE_SCRIM_ALPHA = 0.5f
private const val SECONDS_PER_MINUTE = 60
private const val MILLIS_PER_SECOND = 1_000L
private val DashLengths = floatArrayOf(6f, 4f)

/**
 * One set in the results: its name (the keeper's file for exact copies, else its date and folder), what it can
 * free, the first photos keeper first with their marks, and why they are grouped. Tapping opens the set.
 */
@Composable
internal fun SetCard(set: SetUi, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onOpen,
        shape = SetCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth().testTag(DedupTestTags.setCard(set.key)),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    setTitle(set),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (set.markedBytes > 0) {
                        formatSize(set.markedBytes)
                    } else {
                        stringResource(Res.string.dedup_up_to, formatSize(set.possibleBytes))
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Four equal slots share the row (about 84 dp on a typical phone, as the review's grid): they always fit.
            Row(horizontalArrangement = Arrangement.spacedBy(ThumbnailGap)) {
                val shown = set.members.take(SHOWN_THUMBNAILS)
                val hidden = set.members.size - SHOWN_THUMBNAILS
                shown.forEachIndexed { i, member ->
                    MemberThumbnail(
                        member,
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                        more = if (i == shown.lastIndex && hidden > 0) hidden else 0,
                    )
                }
                repeat(SHOWN_THUMBNAILS - shown.size) { Spacer(Modifier.weight(1f)) }
            }
            Text(
                reason(set),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A photo of a set with its mark: ★ Keep, a filled trash (will be deleted), a dashed trash (only suggested). */
@Composable
internal fun MemberThumbnail(
    member: MemberUi,
    modifier: Modifier = Modifier,
    more: Int = 0,
) {
    Surface(
        shape = ThumbnailShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier,
    ) {
        Box {
            AsyncImage(
                model = thumbnailModel(member.file.path),
                contentDescription = member.file.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (member.file.isVideo) {
                Icon(
                    Icons.Rounded.PlayCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.align(Alignment.Center).size(28.dp),
                )
            }
            when (member.state) {
                MarkState.KEEP -> if (member.isKeeper) KeepBadge(Modifier.align(Alignment.TopStart).padding(4.dp))
                MarkState.DELETE -> DeleteBadge(dashed = false, Modifier.align(Alignment.TopEnd).padding(4.dp))
                MarkState.SUGGESTED -> DeleteBadge(dashed = true, Modifier.align(Alignment.TopEnd).padding(4.dp))
            }
            if (more > 0) {
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = MORE_SCRIM_ALPHA)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(Res.string.dedup_more_photos, more),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun KeepBadge(modifier: Modifier = Modifier) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
        ) {
            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(12.dp))
            Text(stringResource(Res.string.dedup_keep_badge), style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Marked: filled in the error colour. Only suggested: a dashed outline, so it reads as "not yet". */
@Composable
private fun DeleteBadge(dashed: Boolean, modifier: Modifier = Modifier) {
    val error = MaterialTheme.colorScheme.error
    val surface = MaterialTheme.colorScheme.surface
    Box(modifier.size(BadgeSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            if (dashed) {
                drawCircle(surface.copy(alpha = SUGGESTED_BACKDROP_ALPHA))
                drawCircle(
                    error,
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(DashLengths))
                )
            } else {
                drawCircle(error)
            }
        }
        Icon(
            Icons.Rounded.Delete,
            contentDescription = null,
            tint = if (dashed) error else MaterialTheme.colorScheme.onError,
            modifier = Modifier.size(13.dp),
        )
    }
}

@Composable
internal fun setTitle(set: SetUi): String {
    val keeper = set.keeper.file
    return if (set.kind == SetKind.EXACT) {
        keeper.name
    } else {
        "${formatDate(keeper.taken)} · ${keeper.folder.substringAfterLast('/')}"
    }
}

@Composable
private fun reason(set: SetUi): String = when (set.kind) {
    SetKind.EXACT -> stringResource(
        Res.string.dedup_reason_exact,
        set.members.size,
        set.members.map { it.file.folder.substringAfterLast('/') }.distinct().joinToString(", "),
    )
    SetKind.SIMILAR -> stringResource(
        if (set.members.any { it.editedCopy }) {
            Res.string.dedup_reason_similar_edited
        } else {
            Res.string.dedup_reason_similar
        },
        set.members.size,
        set.members.count { it.state != MarkState.KEEP },
    )
    SetKind.SCENE -> {
        val times = set.members.mapNotNull { it.file.dateTaken }
        val span = ((times.maxOrNull() ?: 0L) - (times.minOrNull() ?: 0L)) / MILLIS_PER_SECOND
        val spanText = if (span < SECONDS_PER_MINUTE) {
            stringResource(Res.string.dedup_seconds, maxOf(1, span.toInt()))
        } else {
            stringResource(Res.string.dedup_minutes, (span / SECONDS_PER_MINUTE).toInt())
        }
        stringResource(Res.string.dedup_reason_scene, set.members.size, spanText)
    }
}
