package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.rafee_m.photo.core.session.SessionItem

/**
 * The platform's video player. The swipe screen has at most one, created the first time a video is played and
 * reused for the next videos (no new threads per video); [stop] frees the decoder, [release] everything.
 */
interface VideoEngine {
    /** Opens [path] at [startMs] and starts playing; reports to [listener] (on the main thread). */
    fun load(path: String, startMs: Long, listener: Listener)

    fun play()

    fun pause()

    /** [exact] = false jumps to the nearest key frame (cheap, for scrubbing); true decodes to the exact time. */
    fun seekTo(ms: Long, exact: Boolean)

    fun setMuted(muted: Boolean)

    /** Turns the decoder's fast-seeking mode on while the user scrubs. */
    fun setScrubbing(on: Boolean)

    fun positionMs(): Long

    /** Stops the current video and frees its decoder; the engine can load another one. */
    fun stop()

    /** Frees everything; the engine is not used again. */
    fun release()

    /**
     * Where the video is drawn, fitted into [modifier]'s bounds. At most one is on screen at a time. The screen is
     * kept on while [keepScreenOn] (only while a video plays).
     */
    @Composable
    fun Output(modifier: Modifier, keepScreenOn: Boolean)

    interface Listener {
        fun onReady(durationMs: Long)

        fun onPlayingChanged(playing: Boolean)

        fun onEnded()

        fun onFirstFrame()

        fun onError()
    }
}

/**
 * Which card's video is active and what it is doing. Nothing is created or read until [play]; one video at a time.
 * While its card moves (drag, fly-off) the video is paused and its surface hidden ([hide]): a hardware video
 * surface cannot follow the card's rotation and fading, so the card shows its still frame instead.
 */
@Stable
@Suppress("TooManyFunctions") // One function per user action, plus the player's events.
class VideoState(private val newEngine: () -> VideoEngine) : VideoEngine.Listener {
    /** The card whose video is active (controls shown), or null. */
    var id: Long? by mutableStateOf(null)
        private set

    var playing by mutableStateOf(false)
        private set
    var ended by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var muted by mutableStateOf(false)
        private set
    var fullScreen by mutableStateOf(false)
        private set

    /** Whether the video surface is on screen (false while the card moves, and until play). */
    var surfaceShown by mutableStateOf(false)
        private set

    /** The card's video surface shows a frame (the still image over it can be transparent). */
    val showsVideoInCard: Boolean get() = surfaceShown && frameShown && !fullScreen

    /** Whether the surface shows a frame yet; the still image covers it until then (no black flash). */
    var frameShown by mutableStateOf(false)
        private set

    /** Where the seek bar and time stand; read from the player only while playing (see [refreshPosition]). */
    var shownPositionMs by mutableLongStateOf(0L)
        private set

    /** The engine; its [VideoEngine.Output] draws the video. Null until the first play and after [release]. */
    var engine: VideoEngine? by mutableStateOf(null)
        private set

    /** The active video's media is open in [engine] (false after [release]: play reopens it at [resumeAt]). */
    private var loaded = false
    private var path: String? = null
    private var resumeAt = 0L
    private var resumeAfterScrub = false

    /** Plays card [id]'s video: resumes it if it is the active one, otherwise stops the old one and opens this. */
    fun play(id: Long, path: String) {
        val same = id == this.id && path == this.path
        if (!same) {
            stopActive()
            this.id = id
            this.path = path
            resumeAt = 0L
        }
        surfaceShown = true
        failed = false
        val engine = engine ?: newEngine().also { engine = it }
        if (same && loaded) {
            if (ended) engine.seekTo(0L, exact = true)
            ended = false
            engine.play()
        } else {
            // Reopened after the engine was freed at the end: from the beginning, not straight into the end again.
            if (ended) resumeAt = 0L
            ended = false
            frameShown = false
            engine.setMuted(muted)
            shownPositionMs = resumeAt
            engine.load(path, resumeAt, this)
            loaded = true
        }
    }

    fun pause() {
        engine?.pause()
    }

    /** The card's full-screen button on a video: plays it straight in full screen. */
    fun playFullScreen(item: SessionItem) {
        play(item.id, item.path)
        showFullScreen(true)
    }

    /** Pauses or resumes the active video (a tap on it, or its play button). */
    fun toggle() {
        val id = id ?: return
        val path = path ?: return
        if (playing) pause() else play(id, path)
    }

    /** The card is about to move: pause and show the still frame. The controls stay. */
    fun hide() {
        if (id == null) return
        pause()
        surfaceShown = false
        frameShown = false
    }

    /** Stops the video unless it belongs to card [id] (the card on top changed). */
    fun keepOnly(id: Long) {
        if (this.id != null && this.id != id) stopActive()
    }

    /** The user starts dragging the seek bar: pause (resumed by [endScrub]) and seek fast. */
    fun startScrub() {
        resumeAfterScrub = playing
        pause()
        engine?.setScrubbing(true)
    }

    /** Shows the nearest key frame to [ms] while scrubbing (cheap, no exact decoding per move). */
    fun scrubTo(ms: Long) {
        ended = false
        shownPositionMs = ms
        seekOrRemember(ms, exact = false)
    }

    /** The seek bar is let go at [ms]: the exact frame, then playing again if it was. */
    fun endScrub(ms: Long) {
        shownPositionMs = ms
        engine?.setScrubbing(false)
        seekOrRemember(ms, exact = true)
        if (resumeAfterScrub) engine?.play()
        resumeAfterScrub = false
    }

    /** Seeks the open video; with none open (engine freed, or failed), the next play opens it at [ms]. */
    private fun seekOrRemember(ms: Long, exact: Boolean) {
        if (loaded) engine?.seekTo(ms, exact) else resumeAt = ms
    }

    fun positionMs(): Long = engine?.takeIf { loaded }?.positionMs() ?: resumeAt

    /** Reads the player's position for the seek bar. */
    fun refreshPosition() {
        shownPositionMs = positionMs()
    }

    fun toggleMute() {
        muted = !muted
        engine?.setMuted(muted)
    }

    /** Moves the video to the full-screen surface, or back to the card (both at rest, so the surface is shown). */
    fun showFullScreen(on: Boolean) {
        if (id == null || on == fullScreen) return
        fullScreen = on
        surfaceShown = true
        // The video moves to another surface: covered until that one has a frame. A paused video draws no new
        // frame by itself; seeking to where it is makes the decoder draw that one.
        frameShown = false
        val engine = engine ?: return
        if (loaded && !playing) engine.seekTo(engine.positionMs(), exact = true)
    }

    /**
     * Frees the engine (the app goes to the background, or the screen closes). The active card keeps its controls;
     * playing it again reopens the video where it was.
     */
    fun release() {
        val engine = engine ?: return
        if (loaded) resumeAt = engine.positionMs()
        engine.release()
        this.engine = null
        loaded = false
        playing = false
        surfaceShown = false
        frameShown = false
    }

    private fun stopActive() {
        if (loaded) engine?.stop()
        loaded = false
        id = null
        path = null
        playing = false
        ended = false
        failed = false
        durationMs = 0L
        shownPositionMs = 0L
        fullScreen = false
        surfaceShown = false
        frameShown = false
    }

    override fun onReady(durationMs: Long) {
        this.durationMs = durationMs
    }

    override fun onPlayingChanged(playing: Boolean) {
        this.playing = playing
    }

    override fun onEnded() {
        shownPositionMs = durationMs
        playing = false
        ended = true
    }

    override fun onFirstFrame() {
        frameShown = true
    }

    override fun onError() {
        engine?.stop()
        loaded = false
        playing = false
        failed = true
        surfaceShown = false
    }
}

/** "m:ss", or "h:mm:ss" from an hour on. */
internal fun formatVideoTime(ms: Long): String {
    val total = ms.coerceAtLeast(0L) / MILLIS_PER_SECOND
    val hours = total / SECONDS_PER_HOUR
    val minutes = total % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val seconds = (total % SECONDS_PER_MINUTE).toString().padStart(2, '0')
    return if (hours > 0) "$hours:${minutes.toString().padStart(2, '0')}:$seconds" else "$minutes:$seconds"
}

private const val MILLIS_PER_SECOND = 1000L
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3600L
