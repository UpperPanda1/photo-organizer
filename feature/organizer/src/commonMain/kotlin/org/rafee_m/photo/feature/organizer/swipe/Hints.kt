package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** Drag past this fraction of the card's size (times the gain) and a hint is at full strength. */

/** How strongly a reopened photo shows its decision's hint at rest: the start of that hint's fade-in. */
internal const val RESTING_HINT = 0.35f

/** The keep and delete hints are centred this far up the card (fraction of its height, from the bottom). */
internal const val SIDE_HINT_HEIGHT = 0.7f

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
            RIGHT -> SideHintAlignment(atEnd = false)
            LEFT -> SideHintAlignment(atEnd = true)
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
 * ([dx], [dy]). Full strength exactly where the drag starts to count as a swipe: [threshold] (the swipe distance,
 * a fraction of [width] sideways and of [height] up and down), so the hint shows when letting go decides. Only the
 * hint of the larger movement's direction fades in. A hint that starts at [resting] (a reopened photo's decision)
 * never dips below it while dragged its way, and fades out as a drag the other way grows; a hint with no direction of
 * its own (null) only fades.
 */
@Suppress("LongParameterList") // the drag and the card size, as plain numbers for a pure, testable rule
internal fun hintAlpha(
    direction: HintDirection?,
    dx: Float,
    dy: Float,
    width: Float,
    height: Float,
    threshold: Float,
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
    val growing = if (dominant && along > 0) (along / threshold).coerceIn(0f, 1f) else 0f
    if (growing > 0f) return max(resting, growing)
    val strongest = (max(abs(dx) / width, abs(dy) / height) / threshold).coerceIn(0f, 1f)
    return resting * (1 - strongest)
}

/**
 * At the start or end edge, with the centre at [SIDE_HINT_HEIGHT] of the space's height from its bottom (kept inside
 * the space on a very short card). Start and end follow the layout direction, like [Alignment.CenterStart].
 */
private data class SideHintAlignment(val atEnd: Boolean) : Alignment {
    override fun align(size: IntSize, space: IntSize, layoutDirection: LayoutDirection): IntOffset {
        val end = atEnd != (layoutDirection == LayoutDirection.Rtl)
        val x = if (end) space.width - size.width else 0
        val freeHeight = (space.height - size.height).coerceAtLeast(0)
        val y = (space.height * (1 - SIDE_HINT_HEIGHT) - size.height / 2f).roundToInt().coerceIn(0, freeHeight)
        return IntOffset(x, y)
    }
}
