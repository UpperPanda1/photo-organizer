package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.ui.Alignment
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import kotlin.math.abs
import kotlin.math.max

/** Drag past this fraction of the card's size (times the gain) and a hint is at full strength. */
private const val HINT_GAIN = 3f

/** How strongly a reopened photo shows its decision's hint at rest: the start of that hint's fade-in. */
internal const val RESTING_HINT = 0.35f

/** A swipe direction, as far as the drag hints are concerned. */
internal enum class HintDirection(val testTag: String) {
    LEFT(OrganizerTestTags.HINT_LEFT),
    RIGHT(OrganizerTestTags.HINT_RIGHT),
    UP(OrganizerTestTags.HINT_UP),
    DOWN(OrganizerTestTags.HINT_DOWN),
    ;

    /** Where the hint for a drag this way sits on the card: the side the drag uncovers. */
    val alignment: Alignment
        get() = when (this) {
            RIGHT -> Alignment.CenterStart
            LEFT -> Alignment.CenterEnd
            DOWN -> Alignment.TopCenter
            UP -> Alignment.BottomCenter
        }
}

/** The direction whose hint a reopened photo with [decision] shows at rest; null when its decision has none. */
internal fun restingHint(decision: Decision, swapDirections: Boolean): HintDirection? = when (decision) {
    Decision.KEEP -> if (swapDirections) HintDirection.LEFT else HintDirection.RIGHT
    Decision.DELETE -> if (swapDirections) HintDirection.RIGHT else HintDirection.LEFT
    Decision.MOVE, Decision.UNDECIDED -> null
}

/**
 * How strongly the hint for [direction] shows (0..1, used for its alpha and size) with the card dragged by
 * ([dx], [dy]). Only the hint of the larger movement's direction fades in. A hint that starts at [resting] (a
 * reopened photo's decision) never dips below it while dragged its way, and fades out as a drag the other way grows;
 * a hint with no direction of its own (null) only fades.
 */
@Suppress("LongParameterList") // the drag and the card size, as plain numbers for a pure, testable rule
internal fun hintAlpha(
    direction: HintDirection?,
    dx: Float,
    dy: Float,
    width: Float,
    height: Float,
    resting: Float,
): Float {
    val along = when (direction) {
        HintDirection.RIGHT -> dx / width
        HintDirection.LEFT -> -dx / width
        HintDirection.UP -> -dy / height
        HintDirection.DOWN -> dy / height
        null -> 0f
    }
    val horizontal = direction == HintDirection.LEFT || direction == HintDirection.RIGHT
    val dominant = direction != null && (if (horizontal) abs(dx) >= abs(dy) else abs(dy) > abs(dx))
    val growing = if (dominant && along > 0) (along * HINT_GAIN).coerceIn(0f, 1f) else 0f
    if (growing > 0f) return max(resting, growing)
    val strongest = (max(abs(dx) / width, abs(dy) / height) * HINT_GAIN).coerceIn(0f, 1f)
    return resting * (1 - strongest)
}
