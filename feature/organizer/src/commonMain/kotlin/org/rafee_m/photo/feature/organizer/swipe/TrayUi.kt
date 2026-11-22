package org.rafee_m.photo.feature.organizer.swipe

import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.TrayStyle
import org.rafee_m.photo.feature.organizer.folders.DropTargets

/** The folder tray's content and callbacks; null in [SwipeScreen] hides the tray. */
@Suppress("LongParameterList") // Content plus one callback per tray action; grouping them is the point.
class TrayUi(
    val folders: List<TargetFolder>,
    val style: TrayStyle,
    val expanded: Boolean,
    val targets: DropTargets,
    val onFolder: (TargetFolder) -> Unit,
    val onAdd: () -> Unit,
    val onToggleExpanded: () -> Unit,
    val onToggleStyle: () -> Unit,
    /** The close button of a long-pressed folder: take it out of this session. */
    val onRemove: (TargetFolder) -> Unit = {},
    /** A folder was long-pressed and dragged to a new place: the tray's new order. */
    val onReorder: (List<Long>) -> Unit = {},
)
