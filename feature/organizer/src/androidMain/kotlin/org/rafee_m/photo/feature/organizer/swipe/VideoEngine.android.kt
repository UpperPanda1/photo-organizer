package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberVideoEngineFactory(): () -> VideoEngine {
    val context = LocalContext.current.applicationContext
    return remember(context) { { ExoVideoEngine(context) } }
}
