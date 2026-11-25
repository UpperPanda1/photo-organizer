package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.video_exit_full_screen
import org.rafee_m.photo.feature.organizer.resources.video_failed
import org.rafee_m.photo.feature.organizer.resources.video_full_screen
import org.rafee_m.photo.feature.organizer.resources.video_mute
import org.rafee_m.photo.feature.organizer.resources.video_pause
import org.rafee_m.photo.feature.organizer.resources.video_play
import org.rafee_m.photo.feature.organizer.resources.video_position
import org.rafee_m.photo.feature.organizer.resources.video_replay
import org.rafee_m.photo.feature.organizer.resources.video_time
import org.rafee_m.photo.feature.organizer.resources.video_unmute

/** How often the seek bar and time move while a video plays (nothing runs while it is paused). */
private const val POSITION_TICK_MILLIS = 250L
private const val BAR_SCRIM_ALPHA = 0.6f
private const val TRACK_ALPHA = 0.35f

/** The platform's engine factory; called only when a video is first played. */
@Composable
internal expect fun rememberVideoEngineFactory(): () -> VideoEngine

/**
 * The swipe screen's video state. The engine is freed when the app goes to the background and when the screen
 * leaves, and the video pauses while something [covered] the screen; nothing plays unseen.
 */
@Composable
fun rememberVideoState(covered: Boolean = false): VideoState {
    val newEngine = rememberVideoEngineFactory()
    val video = remember(newEngine) { VideoState(newEngine) }
    LaunchedEffect(video, covered) { if (covered) video.pause() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { video.release() }
    DisposableEffect(video) { onDispose { video.release() } }
    return video
}

/**
 * A video card's player, drawn over its still frame (see [MediaCard]): a play button until it is played; then the
 * surface, a tap anywhere to pause or resume, and [VideoBar] at the bottom.
 */
@Composable
internal fun BoxScope.VideoLayer(item: SessionItem, video: VideoState) {
    if (video.id != item.id) {
        CentreButton(Icons.Rounded.PlayCircle, stringResource(Res.string.video_play)) { video.play(item.id, item.path) }
        return
    }
    PlayerControls(video, fullScreen = false)
}

/** The video over the whole screen; back or the exit button returns it to its card, where it was. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun FullScreenVideo(video: VideoState, modifier: Modifier = Modifier) {
    BackHandler { video.showFullScreen(false) }
    Box(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim)
            .testTag(OrganizerTestTags.VIDEO_FULL_SCREEN),
    ) {
        if (video.surfaceShown) video.engine?.Output(Modifier.fillMaxSize(), keepScreenOn = video.playing)
        PlayerControls(video, fullScreen = true)
    }
}

@Composable
private fun BoxScope.PlayerControls(video: VideoState, fullScreen: Boolean) {
    val toggleLabel = stringResource(if (video.playing) Res.string.video_pause else Res.string.video_play)
    // A tap anywhere pauses or resumes; a drag still moves the card (the tap is cancelled past the touch slop).
    Box(
        Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClickLabel = toggleLabel) {
            video.toggle()
        },
    )
    when {
        video.failed -> Text(
            stringResource(Res.string.video_failed),
            color = OnPhoto,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.align(Alignment.Center).padding(32.dp)
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = BAR_SCRIM_ALPHA)).padding(12.dp),
        )
        video.ended -> CentreButton(Icons.Rounded.Replay, stringResource(Res.string.video_replay), video::toggle)
        !video.playing -> CentreButton(Icons.Rounded.PlayCircle, stringResource(Res.string.video_play), video::toggle)
    }
    // While full screen, only that screen's bar is shown (and polls the position).
    if (fullScreen || !video.fullScreen) {
        VideoBar(
            video,
            fullScreen,
            Modifier.align(Alignment.BottomStart).then(if (fullScreen) Modifier.navigationBarsPadding() else Modifier),
        )
    }
}

@Composable
private fun BoxScope.CentreButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.align(Alignment.Center).size(72.dp).testTag(OrganizerTestTags.VIDEO_PLAY),
    ) {
        Icon(icon, contentDescription = label, tint = OnPhoto, modifier = Modifier.size(64.dp))
    }
}

/** Play/pause, the seek bar with the time, mute, full screen. The seek bar's sideways drag never swipes the card. */
@Composable
private fun VideoBar(video: VideoState, fullScreen: Boolean, modifier: Modifier = Modifier) {
    // Only while playing: four reads a second of the player's clock; the seek bar and time recompose, nothing else.
    LaunchedEffect(video, video.playing) {
        video.refreshPosition()
        while (video.playing) {
            delay(POSITION_TICK_MILLIS)
            video.refreshPosition()
        }
    }
    val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = BAR_SCRIM_ALPHA)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, scrim)))
            .padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 4.dp),
    ) {
        BarButton(
            if (video.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            stringResource(if (video.playing) Res.string.video_pause else Res.string.video_play),
            onClick = video::toggle,
        )
        SeekBar(video, Modifier.weight(1f))
        BarButton(
            if (video.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
            stringResource(if (video.muted) Res.string.video_unmute else Res.string.video_mute),
            OrganizerTestTags.VIDEO_MUTE,
            video::toggleMute,
        )
        BarButton(
            if (fullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
            stringResource(if (fullScreen) Res.string.video_exit_full_screen else Res.string.video_full_screen),
            OrganizerTestTags.VIDEO_FULL_SCREEN_BUTTON,
        ) { video.showFullScreen(!fullScreen) }
    }
}

@Composable
private fun BarButton(icon: ImageVector, label: String, tag: String? = null, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = if (tag != null) Modifier.testTag(tag) else Modifier) {
        Icon(icon, contentDescription = label, tint = OnPhoto)
    }
}

/**
 * Dragging seeks to the nearest key frame as it moves (cheap) and to the exact frame when let go; the video pauses
 * meanwhile and plays on if it was playing.
 */
@Composable
private fun SeekBar(video: VideoState, modifier: Modifier = Modifier) {
    val duration = video.durationMs
    var scrub by remember { mutableStateOf<Float?>(null) }
    val shown = scrub?.let { (it * duration).toLong() } ?: video.shownPositionMs
    val positionLabel = stringResource(Res.string.video_position)
    Column(modifier) {
        Slider(
            value = if (duration > 0) (shown.toFloat() / duration).coerceIn(0f, 1f) else 0f,
            onValueChange = { fraction ->
                if (scrub == null) video.startScrub()
                scrub = fraction
                video.scrubTo((fraction * duration).toLong())
            },
            onValueChangeFinished = {
                scrub?.let { video.endScrub((it * duration).toLong()) }
                scrub = null
            },
            enabled = duration > 0,
            colors = SliderDefaults.colors(
                thumbColor = OnPhoto,
                activeTrackColor = OnPhoto,
                inactiveTrackColor = OnPhoto.copy(alpha = TRACK_ALPHA),
            ),
            modifier = Modifier.testTag(OrganizerTestTags.VIDEO_SEEK).semantics { contentDescription = positionLabel },
        )
        Text(
            stringResource(Res.string.video_time, formatVideoTime(shown), formatVideoTime(duration)),
            color = OnPhoto,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
