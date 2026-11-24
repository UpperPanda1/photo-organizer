package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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

/**
 * The tray's layout and the handle's switch: the [setting] until the handle switches it for this screen. The choice
 * remembers the setting it was made under, so a changed setting replaces it, also when the screen comes back from
 * the back stack (`rememberSaveable` restores its value there without comparing keys).
 */
@Composable
internal fun rememberTrayStyle(setting: TrayStyle): Pair<TrayStyle, () -> Unit> {
    var chosen by rememberSaveable { mutableStateOf<TrayStyle?>(null) }
    var chosenUnder by rememberSaveable { mutableStateOf(setting) }
    val shown = chosen?.takeIf { chosenUnder == setting } ?: setting
    // A setting that replaced the choice ends it for good: going back to the old setting must not revive it.
    if (chosen != null && chosenUnder != setting) SideEffect { chosen = null }
    return shown to {
        chosenUnder = setting
        chosen = if (shown == TrayStyle.CHIPS) TrayStyle.GRID else TrayStyle.CHIPS
    }
}
