package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VideoStateTest {
    private class FakeEngine : VideoEngine {
        val calls = mutableListOf<String>()
        var position = 0L

        override fun load(path: String, startMs: Long, listener: VideoEngine.Listener) {
            calls += "load $path $startMs"
        }

        override fun play() {
            calls += "play"
        }

        override fun pause() {
            calls += "pause"
        }

        override fun seekTo(ms: Long, exact: Boolean) {
            calls += "seek $ms"
        }

        override fun setMuted(muted: Boolean) = Unit

        override fun setScrubbing(on: Boolean) = Unit

        override fun positionMs() = position

        override fun stop() {
            calls += "stop"
        }

        override fun release() {
            calls += "release"
        }

        @Composable
        override fun Output(modifier: Modifier, keepScreenOn: Boolean) = Unit
    }

    private val engines = mutableListOf<FakeEngine>()
    private val video = VideoState { FakeEngine().also { engines += it } }

    @Test
    fun nothingIsCreatedBeforePlay() {
        video.hide()
        video.keepOnly(1)
        video.release()
        assertTrue(engines.isEmpty())
        assertNull(video.id)
    }

    @Test
    fun anotherVideoStopsTheFirstAndReusesTheEngine() {
        video.play(1, "a.mp4")
        video.play(2, "b.mov")
        assertEquals(1, engines.size)
        assertEquals(listOf("load a.mp4 0", "stop", "load b.mov 0"), engines.single().calls)
        assertEquals(2L, video.id)
    }

    @Test
    fun movingTheCardPausesAndHidesTheSurfaceAndPlayResumesWithoutReloading() {
        video.play(1, "a.mp4")
        video.onFirstFrame()
        video.hide()
        assertFalse(video.surfaceShown)
        assertFalse(video.frameShown)
        assertEquals(1L, video.id)
        video.play(1, "a.mp4")
        assertTrue(video.surfaceShown)
        assertEquals(listOf("load a.mp4 0", "pause", "play"), engines.single().calls)
    }

    @Test
    fun afterReleaseThePlayReopensWhereItWas() {
        video.play(1, "a.mp4")
        engines.single().position = 4_000
        video.release()
        assertEquals(listOf("load a.mp4 0", "release"), engines[0].calls)
        video.play(1, "a.mp4")
        assertEquals(2, engines.size)
        assertEquals(listOf("load a.mp4 4000"), engines[1].calls)
    }

    @Test
    fun aNewTopCardStopsTheVideoOfAnother() {
        video.play(1, "a.mp4")
        video.keepOnly(1)
        assertEquals(1L, video.id)
        video.keepOnly(2)
        assertNull(video.id)
        assertEquals(listOf("load a.mp4 0", "stop"), engines.single().calls)
    }

    @Test
    fun anEndedVideoStartsAgainFromTheBeginning() {
        video.play(1, "a.mp4")
        video.onEnded()
        video.play(1, "a.mp4")
        assertEquals(listOf("load a.mp4 0", "seek 0", "play"), engines.single().calls)
        assertFalse(video.ended)
    }

    @Test
    fun replayAfterTheAppWasAwayAtTheEndStartsFromTheBeginning() {
        video.play(1, "a.mp4")
        video.onReady(9_000)
        video.onEnded()
        engines.single().position = 9_000
        video.release()
        video.play(1, "a.mp4")
        assertEquals(listOf("load a.mp4 0"), engines[1].calls)
        assertFalse(video.ended)
    }

    @Test
    fun aSeekWhileTheEngineIsFreedIsWhereTheVideoReopens() {
        video.play(1, "a.mp4")
        video.onReady(9_000)
        engines.single().position = 1_000
        video.release()
        video.startScrub()
        video.scrubTo(5_000)
        video.endScrub(6_000)
        assertEquals(6_000L, video.shownPositionMs)
        video.play(1, "a.mp4")
        assertEquals(listOf("load a.mp4 6000"), engines[1].calls)
        assertEquals(6_000L, video.shownPositionMs)
    }

    @Test
    fun scrubbingPausesAndThenResumesAtTheExactPlace() {
        video.play(1, "a.mp4")
        video.onPlayingChanged(true)
        video.startScrub()
        video.scrubTo(1_000)
        video.endScrub(2_000)
        assertEquals(listOf("load a.mp4 0", "pause", "seek 1000", "seek 2000", "play"), engines.single().calls)
    }

    @Test
    fun timesAreMinutesAndSeconds() {
        assertEquals("0:00", formatVideoTime(0))
        assertEquals("1:05", formatVideoTime(65_400))
        assertEquals("1:02:03", formatVideoTime(3_723_000))
    }
}
