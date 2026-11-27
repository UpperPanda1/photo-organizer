package org.rafee_m.photo

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.feature.organizer.swipe.hasUnplayableVideo

/** Which files the video player reports as unplayable (Media3's track classes need Android: Robolectric). */
@RunWith(AndroidJUnit4::class)
@OptIn(UnstableApi::class)
class UnplayableVideoTest {
    private fun group(mime: String, support: Int) = Tracks.Group(
        TrackGroup(Format.Builder().setSampleMimeType(mime).build()),
        false,
        intArrayOf(support),
        booleanArrayOf(support == C.FORMAT_HANDLED),
    )

    private fun tracks(vararg groups: Tracks.Group) = Tracks(groups.toList())

    @Test
    fun aVideoTrackWithoutADecoderIsUnplayableEvenIfTheSoundPlays() {
        val tracks = tracks(
            group(MimeTypes.VIDEO_AV1, C.FORMAT_UNSUPPORTED_SUBTYPE),
            group(MimeTypes.AUDIO_AAC, C.FORMAT_HANDLED),
        )
        assertTrue(hasUnplayableVideo(tracks))
    }

    @Test
    fun aSupportedVideoTrackIsPlayable() {
        assertFalse(hasUnplayableVideo(tracks(group(MimeTypes.VIDEO_H265, C.FORMAT_HANDLED))))
    }

    @Test
    fun aVideoBeyondTheDecodersLimitsIsStillTried() {
        // The player tries it (often fine, e.g. a slightly too large size); a real failure reports an error.
        assertFalse(hasUnplayableVideo(tracks(group(MimeTypes.VIDEO_H265, C.FORMAT_EXCEEDS_CAPABILITIES))))
    }

    @Test
    fun aFileWithoutPictureOrNotYetReadIsNotReported() {
        assertFalse(hasUnplayableVideo(tracks(group(MimeTypes.AUDIO_AAC, C.FORMAT_HANDLED))))
        assertFalse(hasUnplayableVideo(Tracks.EMPTY))
    }
}
