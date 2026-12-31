package org.rafee_m.photo.feature.batch.rename

/**
 * What the rename screen reports. [onToggle] leaves the file at a path out, or takes it in again; null: not possible
 * here. [sample]: what a pattern alone gives for the first photo (null: nothing).
 */
class RenameActions(
    val onBack: () -> Unit,
    val onChange: ((RenameForm) -> RenameForm) -> Unit,
    val onRename: () -> Unit,
    val sample: (String) -> String?,
    val onToggle: ((String) -> Unit)? = null,
)
