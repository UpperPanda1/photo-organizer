package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.swipe_done_body
import org.rafee_m.photo.feature.organizer.resources.swipe_done_title
import org.rafee_m.photo.feature.organizer.resources.swipe_review_apply

/**
 * Every photo is decided: Review and apply, and a swipe down undoes the last decision as it does on a card. Gives up
 * the deck's last offset (see [DeckState.clear]).
 */
@Suppress("LongParameterList") // The undo swipe needs the same inputs as the deck's.
@Composable
internal fun Finished(
    deck: DeckState,
    config: SwiperConfig,
    canUndo: Boolean,
    onOutcome: (SwipeOutcome) -> Unit,
    onOpenReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(deck) { deck.clear() }
    val flingVelocityPx = with(LocalDensity.current) { config.flingVelocityDp.dp.toPx() }
    // The gesture handler keeps the lambda it started with; it reads the latest callback through this (CLAUDE.md
    // pitfall: pointerInput is not restarted by a recomposition).
    val outcome by rememberUpdatedState(onOutcome)
    Centered(
        modifier.testTag(OrganizerTestTags.SWIPE_FINISHED).undoSwipe(canUndo, config, flingVelocityPx) {
            outcome(SwipeOutcome.UNDO)
        },
    ) {
        Icon(Icons.Rounded.DoneAll, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(Res.string.swipe_done_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.swipe_done_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onOpenReview) { Text(stringResource(Res.string.swipe_review_apply)) }
    }
}

/** A drag that [swipeOutcome] reads as undo (down) calls [onUndo]; every other drag is ignored. */
private fun Modifier.undoSwipe(
    enabled: Boolean,
    config: SwiperConfig,
    flingVelocityPx: Float,
    onUndo: () -> Unit,
): Modifier = if (!enabled) {
    this
} else {
    pointerInput(config, flingVelocityPx) {
        val tracker = VelocityTracker()
        var drag = Offset.Zero
        detectDragGestures(
            onDragStart = {
                tracker.resetTracking()
                drag = Offset.Zero
            },
            onDrag = { change, amount ->
                change.consume()
                tracker.addPointerInputChange(change)
                drag += amount
            },
            onDragEnd = {
                val velocity = tracker.calculateVelocity()
                val outcome = swipeOutcome(
                    dx = drag.x,
                    dy = drag.y,
                    vx = velocity.x,
                    vy = velocity.y,
                    width = size.width.toFloat(),
                    height = upDownSpan(size.width.toFloat(), size.height.toFloat(), config.sameDistanceUpDown),
                    threshold = config.swipeThreshold,
                    flingVelocity = flingVelocityPx,
                )
                if (outcome == SwipeOutcome.UNDO) onUndo()
            },
        )
    }
}
