package org.rafee_m.photo.feature.batch

import androidx.compose.runtime.Composable

/**
 * A folder picker supplied by the app (the organizer's: features never depend on each other). The screen shows
 * [content] over itself while [open]; [start] opens it; [content] hands over the folder the user ticked.
 */
class FolderPickerSlot(
    val open: Boolean,
    val start: () -> Unit,
    val content: @Composable (onPicked: (String) -> Unit) -> Unit,
)
