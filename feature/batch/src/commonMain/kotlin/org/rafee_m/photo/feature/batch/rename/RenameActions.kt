package org.rafee_m.photo.feature.batch.rename

/** What the rename screen reports. [sample]: what a pattern alone gives for the first photo (null: nothing). */
class RenameActions(
    val onBack: () -> Unit,
    val onChange: ((RenameForm) -> RenameForm) -> Unit,
    val onRename: () -> Unit,
    val sample: (String) -> String?,
)
