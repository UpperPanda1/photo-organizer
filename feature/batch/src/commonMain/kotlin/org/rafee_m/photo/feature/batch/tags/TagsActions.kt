package org.rafee_m.photo.feature.batch.tags

/** What the screen reports. [onType]: the field's text, with each letter; [onAdd]: text whose tags are to be added. */
@Suppress("LongParameterList") // One callback per user action.
class TagsActions(
    val onBack: () -> Unit,
    val onType: (String) -> Unit,
    val onAdd: (String) -> Unit,
    val onTap: (TagChip) -> Unit,
    val onKeepDate: (Boolean) -> Unit,
    val onToggle: (String) -> Unit,
    val onStart: () -> Unit,
    val onUndo: () -> Unit,
)

/** [onRest]: back to the screen with the photos that were not done. */
class TagRunActions(
    val onStop: () -> Unit,
    val onUndo: () -> Unit,
    val onRest: () -> Unit,
    val onClose: () -> Unit,
)
