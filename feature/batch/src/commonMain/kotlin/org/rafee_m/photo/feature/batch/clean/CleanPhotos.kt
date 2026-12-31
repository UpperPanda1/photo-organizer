package org.rafee_m.photo.feature.batch.clean

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.Findings
import org.rafee_m.photo.core.batch.metadata.Look
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.core.batch.metadata.NotCleanable
import org.rafee_m.photo.core.designsystem.component.SettingsHeading
import org.rafee_m.photo.core.media.thumbnailModel
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.clean_damaged
import org.rafee_m.photo.feature.batch.resources.clean_left_alone
import org.rafee_m.photo.feature.batch.resources.clean_left_out
import org.rafee_m.photo.feature.batch.resources.clean_looking_at_it
import org.rafee_m.photo.feature.batch.resources.clean_loses
import org.rafee_m.photo.feature.batch.resources.clean_loses_nothing
import org.rafee_m.photo.feature.batch.resources.clean_not_supported
import org.rafee_m.photo.feature.batch.resources.clean_photos
import org.rafee_m.photo.feature.batch.resources.clean_photos_hint
import org.rafee_m.photo.feature.batch.resources.kind_video
import org.rafee_m.photo.feature.batch.resources.rename_example

private const val LEFT_OUT_ALPHA = 0.38f
private val ThumbnailSize = 48.dp
private val ThumbnailShape = RoundedCornerShape(8.dp)

@Composable
internal fun PhotosHeader(state: CleanState) {
    Column {
        SettingsHeading(stringResource(Res.string.clean_photos))
        Column(Modifier.padding(start = 32.dp, end = 32.dp, bottom = 8.dp)) {
            Small(stringResource(Res.string.clean_photos_hint))
            if (state.isLooked && state.notCleanable > 0) {
                Small(
                    pluralStringResource(Res.plurals.clean_left_alone, state.notCleanable, state.notCleanable),
                    MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

/** One photo: its picture, its name (and that of its copy), and what goes from it. A tap leaves it out. */
@Composable
internal fun PhotoRow(state: CleanState, form: CleanForm, photo: RenameFile, onToggle: (String) -> Unit) {
    val look = state.looks[photo.path]
    val canChoose = look != null && look.problem == null
    val isIn = canChoose && photo.path !in state.leftOut
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isIn, enabled = canChoose, role = Role.Checkbox) { onToggle(photo.path) }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
            .testTag(BatchTestTags.CLEAN_PHOTO),
    ) {
        AsyncImage(
            model = thumbnailModel(photo.path),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(ThumbnailSize)
                .alpha(if (isIn) 1f else LEFT_OUT_ALPHA)
                .clip(ThumbnailShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Column(Modifier.weight(1f)) {
            val copy =
                state.plan?.names?.get(photo.path)?.takeIf { form.saveAs == SaveAs.COPIES && isIn && state.isPlanned }
            Text(
                if (copy == null || copy == photo.name) {
                    photo.name
                } else {
                    stringResource(Res.string.rename_example, photo.name, copy)
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            photo.folderName?.takeIf { state.folders > 1 }?.let { Small(it) }
            WhatHappens(look, isIn, form)
        }
        if (canChoose) Checkbox(checked = isIn, onCheckedChange = null)
    }
}

@Composable
private fun WhatHappens(look: Look?, isIn: Boolean, form: CleanForm) = when {
    look == null -> Small(stringResource(Res.string.clean_looking_at_it))
    look.problem == NotCleanable.NOT_SUPPORTED -> Small(stringResource(Res.string.clean_not_supported))
    look.problem == NotCleanable.DAMAGED ->
        Small(stringResource(Res.string.clean_damaged), MaterialTheme.colorScheme.tertiary)
    !isIn -> Small(stringResource(Res.string.clean_left_out))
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

@Composable
private fun Small(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color)
}
