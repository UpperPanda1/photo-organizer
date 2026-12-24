package org.rafee_m.photo.core.designsystem.component

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** A spinner that appears only if loading takes a noticeable time, so quick folders do not flash it. */
@Composable
fun DelayedProgress() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(PROGRESS_DELAY_MILLIS)
        visible = true
    }
    if (visible) CircularProgressIndicator()
}

private const val PROGRESS_DELAY_MILLIS = 150L
