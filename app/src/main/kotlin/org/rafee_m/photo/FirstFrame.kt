package org.rafee_m.photo

import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewTreeObserver

/** Longest the first frame waits for the settings; after that it is drawn with the defaults. */
internal const val FIRST_FRAME_TIMEOUT_MILLIS = 500L

/**
 * Skips drawing this view's window until [ready] (or [FIRST_FRAME_TIMEOUT_MILLIS] have passed), then removes itself.
 * Used so the first frame already has the user's theme instead of flashing the default one: reading the settings
 * takes a few milliseconds and runs in parallel with the first composition, and Android's splash screen stays up
 * meanwhile. The timeout keeps a slow or broken storage from leaving the window blank.
 */
internal fun View.holdDrawingUntil(ready: () -> Boolean) {
    if (ready()) return
    var timedOut = false
    val handler = Handler(Looper.getMainLooper())
    val timeout = Runnable {
        timedOut = true
        invalidate()
    }
    handler.postDelayed(timeout, FIRST_FRAME_TIMEOUT_MILLIS)
    viewTreeObserver.addOnPreDrawListener(
        object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!ready() && !timedOut) return false
                handler.removeCallbacks(timeout)
                viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        },
    )
}
