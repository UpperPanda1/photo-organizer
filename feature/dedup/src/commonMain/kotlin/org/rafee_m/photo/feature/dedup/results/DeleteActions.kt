package org.rafee_m.photo.feature.dedup.results

/** What the delete flow reports. Every callback has a default so screens and previews can leave it out. */
@Suppress("LongParameterList") // One callback per user action; grouping them is the point.
class DeleteActions(
    val onDelete: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onClose: () -> Unit = {},
)
