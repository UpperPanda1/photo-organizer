package org.rafee_m.photo

import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/** The first frame waits for the settings, so it is never drawn in the wrong theme. */
@RunWith(AndroidJUnit4::class)
class FirstFrameTest {
    private val view = View(ApplicationProvider.getApplicationContext())

    // dispatchOnPreDraw() returns true when a listener cancels the frame.
    private fun frameCancelled() = view.viewTreeObserver.dispatchOnPreDraw()

    @Test
    fun framesAreSkippedUntilReadyAndThenNeverAgain() {
        var ready = false
        view.holdDrawingUntil { ready }
        assertTrue(frameCancelled())
        assertTrue(frameCancelled())
        ready = true
        assertFalse(frameCancelled())
        ready = false
        assertFalse("the hold ends for good once released", frameCancelled())
    }

    @Test
    fun aSettingsFileThatNeverArrivesHoldsTheScreenOnlyBriefly() {
        view.holdDrawingUntil { false }
        assertTrue(frameCancelled())
        ShadowLooper.idleMainLooper(FIRST_FRAME_TIMEOUT_MILLIS - 1, TimeUnit.MILLISECONDS)
        assertTrue(frameCancelled())
        ShadowLooper.idleMainLooper(1, TimeUnit.MILLISECONDS)
        assertFalse("drawn with the defaults after the timeout", frameCancelled())
    }

    @Test
    fun nothingIsHeldWhenAlreadyReady() {
        view.holdDrawingUntil { true }
        assertFalse(frameCancelled())
    }
}
