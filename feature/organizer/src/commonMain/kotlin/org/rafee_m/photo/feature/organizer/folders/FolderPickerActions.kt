package org.rafee_m.photo.feature.organizer.folders

/** Callbacks of [FolderPicker]; paths are absolute. */
@Suppress("LongParameterList") // One callback per user action; grouping them is the point.
class FolderPickerActions(
    val onClose: () -> Unit,
    val onUp: () -> Unit,
    val onOpen: (String) -> Unit,
    val onOpenTrail: (Int) -> Unit,
    val onToggle: (String) -> Unit,
    /** A new folder with this name inside the open folder. */
    val onCreate: (String) -> Unit,
    /** Add the ticked folders. */
    val onDone: () -> Unit,
)
