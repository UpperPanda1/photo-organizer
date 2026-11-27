package org.rafee_m.photo.feature.dedup.results

/** What the set detail reports. */
@Suppress("LongParameterList") // One callback per user action; grouping them is the point.
class SetDetailActions(
    val onClose: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onKeep: (path: String, keep: Boolean) -> Unit,
    val onAccept: () -> Unit,
    val onNotDuplicates: () -> Unit,
    val onCompare: (a: String, b: String) -> Unit,
)
