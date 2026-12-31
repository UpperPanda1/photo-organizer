package org.rafee_m.photo.feature.batch.clean

import org.rafee_m.photo.feature.batch.rename.RenameForm

/** What the screen reports. [sample]: what a pattern alone gives for the first photo (null: nothing). */
@Suppress("LongParameterList") // One callback per user action.
class CleanActions(
    val onBack: () -> Unit,
    val onChange: ((CleanForm) -> CleanForm) -> Unit,
    val onChangeNames: ((RenameForm) -> RenameForm) -> Unit,
    val onToggle: (String) -> Unit,
    val onPickFolder: () -> Unit,
    val onClean: () -> Unit,
    val sample: (String) -> String?,
)
