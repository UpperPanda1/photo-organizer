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
    /** The folder step's actions. */
    val folders: FolderStepActions,
    /** Create the session (with nothing ticked: "Skip", every universal folder). */
    val onStart: () -> Unit,
)

/** Callbacks of the folder step; folders are named by path. */
@Suppress("LongParameterList") // One callback per user action; grouping them is the point.
class FolderStepActions(
    val onToggle: (String) -> Unit,
    val onRemove: (String) -> Unit,
    val onStar: (String) -> Unit,
    val onUnstar: (String) -> Unit,
    val onReorderUniversal: (List<String>) -> Unit,
    val onReorderSelected: (List<String>) -> Unit,
    val onSort: (FolderSort) -> Unit,
    /** Store the universal folders as shown. */
    val onSaveUniversal: () -> Unit,
    /** Open the folder picker. */
    val onAdd: () -> Unit,
)
