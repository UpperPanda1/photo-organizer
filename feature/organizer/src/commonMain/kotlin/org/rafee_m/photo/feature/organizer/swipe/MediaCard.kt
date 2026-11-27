package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.formatDate
import org.rafee_m.photo.feature.organizer.formatSize
import org.rafee_m.photo.feature.organizer.imageModel
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.card_no_preview

private const val DETAILS_SCRIM_ALPHA = 0.6f
private val CardShape = RoundedCornerShape(28.dp)

/**
 * One photo or video fitted into a rounded card; at the bottom, the [details] chosen in the settings (null: none).
 * With [video], a video card can be played in place ([VideoLayer]): the video surface lies under the still frame,
 * which turns transparent once the video shows a frame, so starting never flashes black. The video's controls are
 * above [overlay] (the drag hints), so the hints never take their taps.
 */
@Composable
internal fun MediaCard(
    item: SessionItem,
    details: SwiperConfig?,
    modifier: Modifier = Modifier,
    buttons: CardActions? = null,
    video: VideoState? = null,
    overlay: @Composable () -> Unit = {},
) {
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize().clip(CardShape)) {
            // Set only by the image's own result: a file deleted elsewhere, damaged, or in a format the phone
            // cannot decode (HEIC before Android 9) says so instead of showing an empty card.
            var failed by remember(item.path) { mutableStateOf(false) }
            val playable = video != null && item.type == MediaType.VIDEO
            val active = video?.id == item.id && playable
            if (active) CardVideoSurface(video)
            // Coil decodes at this composable's size: a card-sized bitmap, not the full-resolution photo.
            AsyncImage(
                model = imageModel(item.path),
                contentDescription = item.name,
                contentScale = ContentScale.Fit,
                onSuccess = { failed = false },
                onError = { failed = true },
                modifier = Modifier.fillMaxSize().then(if (active) Modifier.uncoversVideo(video) else Modifier),
            )
            // A playing video shows its own state; otherwise a file that cannot be shown says so, a video has a badge.
            if (!active) Badge(item, failed, playable)
            if (details != null && details.showsDetails && !active) {
                Details(item, details, Modifier.align(Alignment.BottomStart))
            }
            overlay()
            if (playable) VideoLayer(item, video)
            if (details != null && buttons != null) {
                // A playing video's own bar has the full-screen button: not a second one in the corner.
                val shown = if (active) CardActions(onOpenElsewhere = buttons.onOpenElsewhere) else buttons
                CardButtons(item, details, shown)
            }
        }
    }
}

/** The active video on its card, under the still frame; not while the card moves or full screen shows it. */
@Composable
private fun CardVideoSurface(video: VideoState) {
    if (video.surfaceShown && !video.fullScreen) {
        video.engine?.Output(Modifier.fillMaxSize(), keepScreenOn = video.playing)
    }
}

/**
 * The still frame over the video turns transparent once the video shows a frame. Read in the layer: the first frame
 * only redraws, it does not recompose the card.
 */
private fun Modifier.uncoversVideo(video: VideoState): Modifier =
    graphicsLayer { alpha = if (video.showsVideoInCard) 0f else 1f }

@Composable
private fun BoxScope.Badge(item: SessionItem, failed: Boolean, playable: Boolean) {
    if (failed) {
        NoPreview(Modifier.align(Alignment.Center))
    } else if (item.type == MediaType.VIDEO && !playable) {
        Icon(
            Icons.Rounded.PlayCircle,
            contentDescription = null,
            tint = OnPhoto,
            modifier = Modifier.align(Alignment.Center).size(64.dp),
        )
    }
}

/** In place of a photo that cannot be shown; the photo can still be decided or opened elsewhere. */
@Composable
private fun NoPreview(modifier: Modifier = Modifier) {
    Column(modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            Icons.Rounded.BrokenImage,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Text(
            stringResource(Res.string.card_no_preview),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The chosen details: the file name on its own line, then size · date (or whichever of the two is shown). */
@Composable
private fun Details(item: SessionItem, config: SwiperConfig, modifier: Modifier = Modifier) {
    val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = DETAILS_SCRIM_ALPHA)
    Column(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, scrim)))
            .padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 16.dp),
    ) {
        if (config.showFileName) {
            Text(
                item.name,
                style = MaterialTheme.typography.titleSmall,
                color = OnPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val facts = listOfNotNull(
            formatSize(item.sizeBytes).takeIf { config.showSize },
            formatDate(item.dateTaken).takeIf { config.showDate },
        )
        if (facts.isNotEmpty()) {
            Text(facts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = OnPhoto)
        }
    }
}
