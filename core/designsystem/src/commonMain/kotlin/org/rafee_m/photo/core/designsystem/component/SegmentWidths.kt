package org.rafee_m.photo.core.designsystem.component

// Material's segmented button puts its label beside an 18 dp check mark and an 8 dp gap, and keeps that room whether
// the segment is selected or not (an unselected label is centred over it); 12 dp padding each side.
private const val CHECK_ROOM = 26f
private const val FULL_PADDING = 24f
private const val SMALL_PADDING = 4f

/**
 * The widths (dp) of a row of segments whose labels are [labels] dp wide, in a row [available] dp wide. Equal while
 * every label fits an equal share with full padding (the usual look). Otherwise each segment gets its label and the
 * check mark's room, with full padding if all fit so, else with little; what is left is shared equally, so a long
 * label takes room from short ones. With too little room even then, each gets its share in proportion to its need.
 * A segment's width never depends on which one is selected, so nothing moves when a choice is tapped.
 */
internal fun segmentWidths(labels: List<Float>, available: Float): List<Float> {
    val equal = available / labels.size
    if (labels.all { it + CHECK_ROOM + FULL_PADDING <= equal }) return labels.map { equal }
    val roomy = labels.map { it + CHECK_ROOM + FULL_PADDING }
    val needs = if (roomy.sum() <= available) roomy else labels.map { it + CHECK_ROOM + SMALL_PADDING }
    val total = needs.sum()
    return if (total <= available) {
        needs.map { it + (available - total) / labels.size }
    } else {
        needs.map { it * available / total }
    }
}

/** The widest label a segment [width] dp wide shows whole: the selected one also shows the check mark. */
internal fun segmentLabelRoom(width: Float, selected: Boolean): Float =
    (width - SMALL_PADDING - if (selected) CHECK_ROOM else 0f).coerceAtLeast(0f)
