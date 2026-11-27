package org.rafee_m.photo.feature.organizer.swipe

import android.content.Context
import android.net.Uri
import android.view.SurfaceView
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.FileDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.video.MediaCodecVideoRenderer
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.avi.AviExtractor
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.extractor.mp4.FragmentedMp4Extractor
import androidx.media3.extractor.mp4.Mp4Extractor
import java.io.File

/**
 * Media3 ExoPlayer, built with only what local videos need, so R8 drops the rest: hardware (MediaCodec) video and
 * audio decoders, no text, metadata or image renderers; files only (no network or content data sources); the
 * containers [mediaTypeOf] counts as video (MP4/MOV/M4V/3GP, fragmented MP4, MKV/WebM, AVI). HEVC, AVC, VP9, AV1
 * play wherever the phone has a decoder for them; Dolby Vision (iPhone HDR) falls back to its HEVC/AVC layer.
 */
@OptIn(UnstableApi::class)
internal class ExoVideoEngine(context: Context) : VideoEngine {
    private val player: ExoPlayer = ExoPlayer.Builder(context, renderers(context), mediaSources())
        .setLoadControl(localFileBuffers())
        // Pauses for calls and other apps' sound, and when headphones are unplugged. No wake lock: the screen is
        // kept on while playing instead (see Output), and nothing plays in the background.
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
            true,
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NONE)
        .build()

    private var listener: VideoEngine.Listener? = null

    /** Width / height of the video as shown (already turned upright by the decoder); 0 until known. */
    private var aspect by mutableFloatStateOf(0f)

    init {
        player.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    listener?.onPlayingChanged(isPlaying)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_READY -> listener?.onReady(player.duration.coerceAtLeast(0L))
                        Player.STATE_ENDED -> listener?.onEnded()
                        else -> Unit
                    }
                }

                override fun onTracksChanged(tracks: Tracks) {
                    // Without this the sound would play over the still frame, as if the video were frozen.
                    if (hasUnplayableVideo(tracks)) listener?.onError()
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    aspect = if (videoSize.width > 0 && videoSize.height > 0) {
                        videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                    } else {
                        0f
                    }
                }

                override fun onRenderedFirstFrame() {
                    listener?.onFirstFrame()
                }

                override fun onPlayerError(error: PlaybackException) {
                    listener?.onError()
                }
            },
        )
    }

    override fun load(path: String, startMs: Long, listener: VideoEngine.Listener) {
        this.listener = listener
        player.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))), startMs)
        player.playWhenReady = true
        player.prepare()
    }

    override fun play() = player.play()

    override fun pause() = player.pause()

    override fun seekTo(ms: Long, exact: Boolean) {
        player.setSeekParameters(if (exact) SeekParameters.EXACT else SeekParameters.CLOSEST_SYNC)
        player.seekTo(ms)
    }

    override fun setMuted(muted: Boolean) {
        player.volume = if (muted) 0f else 1f
    }

    override fun setScrubbing(on: Boolean) {
        player.isScrubbingModeEnabled = on
    }

    override fun positionMs(): Long = player.currentPosition

    override fun stop() {
        // Stopping disables the renderers, which frees the decoders; the player's threads stay, idle.
        player.stop()
        player.clearMediaItems()
    }

    override fun release() {
        listener = null
        player.release()
    }

    /**
     * A SurfaceView: the display hardware draws the video directly (no copy through the app's GPU work), the
     * cheapest way to show it. Sized to the video's shape inside [modifier]; the screen stays on only while this
     * view is on screen with [keepScreenOn].
     */
    @Composable
    override fun Output(modifier: Modifier, keepScreenOn: Boolean) {
        Box(modifier, contentAlignment = Alignment.Center) {
            val ratio = aspect
            AndroidView(
                factory = { SurfaceView(it).also(player::setVideoSurfaceView) },
                modifier = if (ratio > 0f) Modifier.aspectRatio(ratio) else Modifier.fillMaxSize(),
                update = { it.keepScreenOn = keepScreenOn },
                onRelease = player::clearVideoSurfaceView,
            )
        }
    }
}

/**
 * The file has a picture this phone has no decoder for (e.g. AV1 or 10-bit HEVC on an older phone, Dolby Vision
 * without a fallback layer). The player would then play only the sound and report no error. A picture beyond the
 * decoder's stated limits is still tried, as Media3 does: it often plays, and a real failure is reported as an error.
 */
fun hasUnplayableVideo(tracks: Tracks): Boolean =
    tracks.containsType(C.TRACK_TYPE_VIDEO) && !tracks.isTypeSupported(C.TRACK_TYPE_VIDEO, ALLOW_EXCEEDS_CAPABILITIES)

/** A picture beyond the decoder's stated limits counts as supported (it is tried). */
private const val ALLOW_EXCEEDS_CAPABILITIES = true

@OptIn(UnstableApi::class)
private fun renderers(context: Context) = RenderersFactory { handler, videoListener, audioListener, _, _ ->
    arrayOf(
        MediaCodecVideoRenderer.Builder(context)
            .setMediaCodecSelector(MediaCodecSelector.DEFAULT)
            // A decoder that fails to start (e.g. too many open, or a profile it cannot do) falls back to the next.
            .setEnableDecoderFallback(true)
            .setEventHandler(handler)
            .setEventListener(videoListener)
            .build(),
        MediaCodecAudioRenderer(context, MediaCodecSelector.DEFAULT, handler, audioListener),
    )
}

@OptIn(UnstableApi::class)
private fun mediaSources() = ProgressiveMediaSource.Factory(
    FileDataSource.Factory(),
    ExtractorsFactory { arrayOf(Mp4Extractor(), FragmentedMp4Extractor(), MatroskaExtractor(), AviExtractor()) },
)

/**
 * Local files need far less buffering than the defaults (50 s, sized for networks): start after half a second,
 * read ahead between 10 and 30 s. The gap lets reading pause and resume in bursts instead of trickling.
 */
@OptIn(UnstableApi::class)
private fun localFileBuffers() = DefaultLoadControl.Builder()
    .setBufferDurationsMs(MIN_BUFFER_MS, MAX_BUFFER_MS, START_BUFFER_MS, START_BUFFER_MS * 2)
    .build()

private const val MIN_BUFFER_MS = 10_000
private const val MAX_BUFFER_MS = 30_000
private const val START_BUFFER_MS = 500
