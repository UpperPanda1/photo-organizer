package org.rafee_m.photo.feature.batch.clean

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.Findings
import org.rafee_m.photo.core.batch.metadata.Look
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.core.batch.metadata.NotCleanable
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.PhotoRow
import org.rafee_m.photo.feature.batch.Small
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.clean_damaged
import org.rafee_m.photo.feature.batch.resources.clean_looking_at_it
import org.rafee_m.photo.feature.batch.resources.clean_loses
import org.rafee_m.photo.feature.batch.resources.clean_loses_nothing
import org.rafee_m.photo.feature.batch.resources.clean_not_supported
import org.rafee_m.photo.feature.batch.resources.kind_video
import org.rafee_m.photo.feature.batch.resources.photo_left_out
import org.rafee_m.photo.feature.batch.resources.rename_example

/** One photo: its name (and that of its copy), and what goes from it. */
@Composable
internal fun CleanPhotoRow(state: CleanState, form: CleanForm, photo: RenameFile, onToggle: (String) -> Unit) {
    val look = state.looks[photo.path]
    val canChoose = look != null && look.problem == null
    val isIn = canChoose && photo.path !in state.leftOut
    val copy =
        state.plan?.names?.get(photo.path)?.takeIf { form.saveAs == SaveAs.COPIES && isIn && state.isPlanned }
    PhotoRow(
        photo = photo,
        title = if (copy == null || copy == photo.name) {
            photo.name
        } else {
            stringResource(Res.string.rename_example, photo.name, copy)
        },
        showFolder = state.folders > 1,
        canChoose = canChoose,
        isIn = isIn,
        onToggle = onToggle,
        modifier = Modifier.testTag(BatchTestTags.CLEAN_PHOTO),
    ) { WhatHappens(look, isIn, form) }
}

@Composable
private fun WhatHappens(look: Look?, isIn: Boolean, form: CleanForm) = when {
    look == null -> Small(stringResource(Res.string.clean_looking_at_it))
    look.problem == NotCleanable.NOT_SUPPORTED -> Small(stringResource(Res.string.clean_not_supported))
    look.problem == NotCleanable.DAMAGED ->
        Small(stringResource(Res.string.clean_damaged), MaterialTheme.colorScheme.tertiary)
    !isIn -> Small(stringResource(Res.string.photo_left_out))
    look.found.has(form.choice) ->
        Small(stringResource(Res.string.clean_loses, going(look.found, form)), MaterialTheme.colorScheme.primary)
    else -> Small(stringResource(Res.string.clean_loses_nothing))
}

@Composable
private fun going(found: Findings, form: CleanForm): String {
    val kinds =
        MetadataKind.entries.filter { it in found.kinds && it in form.choice.kinds }.map { stringResource(it.label) }
    val video =
        if (found.hiddenVideo && form.choice.hiddenVideo) listOf(stringResource(Res.string.kind_video)) else emptyList()
    return (kinds + video).joinToString(" · ")
}
