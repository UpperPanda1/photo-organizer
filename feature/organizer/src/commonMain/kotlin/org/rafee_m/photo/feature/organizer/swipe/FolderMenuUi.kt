package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.picker_add_folder

/**
 * The folders a long press on the card lists, and what choosing one does; null in [SwipeScreen] turns the list off.
 * Independent of the tray, so the list also works while the tray is hidden in the settings.
 */
class FolderMenuUi(
    val folders: List<TargetFolder>,
    /** A folder was chosen: the photo moves into it (the same as tapping its tile in the tray). */
    val onFolder: (TargetFolder) -> Unit,
    /** The session has no folders yet: open the folder picker. */
    val onAdd: () -> Unit,
)

/** Rows the list shows at once: six and half of the seventh, so a longer list shows that it scrolls. */
private const val VISIBLE_ROWS = 6.5f

/** A menu row's height (Material's own minimum for a menu item) and the menu's padding above and below its rows. */
private val RowHeight = 48.dp
private val MenuPadding = 8.dp

/**
 * The folder list, opened at [at] (the long-pressed point in the card, null: closed) beside the finger; nothing
 * without a [menu]. A menu like
 * every other one in the app: a tap outside it or Back only closes it. Names only (the tray already shows the
 * colours); two folders of the same name also show their parent folder; a reopened photo's folder has a check.
 */
@Composable
internal fun CardFolderMenu(at: Offset?, menu: FolderMenuUi?, item: SessionItem, onClose: () -> Unit) {
    if (menu == null) return
    // The last place it opened at: the menu keeps its place while it fades out after closing. Read only when placing.
    val anchor = remember { mutableStateOf(Offset.Zero) }
    if (at != null) anchor.value = at
    Box(Modifier.offset { anchor.value.round() }) {
        DropdownMenu(
            expanded = at != null,
            onDismissRequest = onClose,
            modifier = Modifier
                .heightIn(max = RowHeight * VISIBLE_ROWS + MenuPadding * 2)
                .testTag(OrganizerTestTags.CARD_FOLDER_MENU),
        ) {
            if (menu.folders.isEmpty()) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.picker_add_folder)) },
                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    onClick = {
                        onClose()
                        menu.onAdd()
                    },
                    modifier = Modifier.testTag(OrganizerTestTags.CARD_FOLDER_ADD),
                )
            }
            val shared = sharedNames(menu.folders)
            val chosen = item.targetFolderId.takeIf { item.decision == Decision.MOVE }
            menu.folders.forEach { folder ->
                val isChosen = folder.id == chosen
                DropdownMenuItem(
                    text = { FolderName(folder, withParent = folder.name.lowercase() in shared) },
                    trailingIcon = if (isChosen) ({ Icon(Icons.Rounded.Check, contentDescription = null) }) else null,
                    onClick = {
                        onClose()
                        menu.onFolder(folder)
                    },
                    modifier = Modifier
                        .semantics { selected = isChosen }
                        .testTag(OrganizerTestTags.cardFolder(folder.id)),
                )
            }
        }
    }
}

@Composable
private fun FolderName(folder: TargetFolder, withParent: Boolean) {
    Column {
        Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (withParent) {
            Text(
                parentName(folder.path),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Folder names (ignoring case) that more than one of [folders] has. */
internal fun sharedNames(folders: List<TargetFolder>): Set<String> =
    folders.groupingBy { it.name.lowercase() }.eachCount().filterValues { it > 1 }.keys

/** The name of the folder that holds [path] ("/sd/DCIM/Screenshots" → "DCIM"). */
internal fun parentName(path: String): String = path.trimEnd('/').substringBeforeLast('/').substringAfterLast('/')

/**
 * A long press on the card opens [deck]'s folder list where the finger is; TalkBack offers it as an action named
 * [label]. Separate from the drag gesture and never consumes movement: a drag before the long press cancels it, a drag
 * after it still swipes (the drag closes the list). A finger held still and lifted after the long press has its
 * release taken before the card's own buttons see it, so it is never also a tap (a playing video's tap would pause
 * it). Nothing runs between events: holding still draws no frames.
 */
internal fun Modifier.opensFolderMenu(deck: DeckState, label: String): Modifier =
    semantics {
        onLongClick(label) {
            deck.showMenu(Offset(deck.width / 2, deck.height / 2))
            true
        }
    }.pointerInput(deck) {
        awaitEachGesture {
            // In the main pass, after the card's children: waiting in the initial pass would hand the same down to
            // awaitLongPressOrCancellation, which cancels when a child (a playing video's tap area) has taken it.
            val down = awaitFirstDown(requireUnconsumed = false)
            val held = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
            deck.showMenu(held.position)
            // Held still and lifted: the release is ours. Moved past the touch slop: a drag, which owns the rest of the
            // touch (a release taken from it would cancel the swipe).
            var moved = Offset.Zero
            var still = true
            var change: PointerInputChange?
            do {
                change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == held.id }
                if (change != null) {
                    moved += change.positionChangeIgnoreConsumed()
                    still = moved.getDistance() <= viewConfiguration.touchSlop
                    if (still && change.changedToUp()) change.consume()
                }
            } while (change != null && change.pressed && still)
        }
    }
