package org.rafee_m.photo.feature.batch

/** What the dialogs of a running or finished rename report. */
class RunActions(
    val onStop: () -> Unit,
    val onContinue: () -> Unit,
    val onUndo: () -> Unit,
    val onClose: () -> Unit,
)
