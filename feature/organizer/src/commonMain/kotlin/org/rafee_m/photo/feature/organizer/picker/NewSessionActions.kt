package org.rafee_m.photo.feature.organizer.picker

import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.organizer.SortChoice

/** Callbacks of [NewSessionScreen], grouped so the screen's signature stays readable. */
@Suppress("LongParameterList") // One callback per user action; grouping them is the point.
class NewSessionActions(
    val onClose: () -> Unit,
    val onUp: () -> Unit,
    val onRequestAccess: () -> Unit,
    val onOpenRoot: (StorageRoot) -> Unit,
    val onOpen: (FolderEntry) -> Unit,
    val onOpenTrail: (Int) -> Unit,
    val onToggle: (FolderEntry) -> Unit,
    val onToggleCurrentFolder: () -> Unit,
    val onMediaType: (MediaType, Boolean) -> Unit,
    val onSort: (SortChoice) -> Unit,
    /** Scan the selection and go on to the folder step. */
    val onNext: () -> Unit,
    val onToggleFolder: (Long) -> Unit,
    val onAddFolder: () -> Unit,
    /** Create the session; the argument says whether to include the universal folders. */
    val onStart: (Boolean) -> Unit,
)
