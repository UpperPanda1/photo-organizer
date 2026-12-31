package org.rafee_m.photo.feature.batch.clean

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MotionPhotosOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsHeading
import org.rafee_m.photo.core.designsystem.component.SettingsInfo
import org.rafee_m.photo.core.designsystem.component.SettingsLink
import org.rafee_m.photo.core.designsystem.component.SettingsSegmented
import org.rafee_m.photo.core.designsystem.component.SettingsSwitch
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.clean_folder
import org.rafee_m.photo.feature.batch.resources.clean_keep_date
import org.rafee_m.photo.feature.batch.resources.clean_keep_date_off
import org.rafee_m.photo.feature.batch.resources.clean_keep_date_on
import org.rafee_m.photo.feature.batch.resources.clean_kept
import org.rafee_m.photo.feature.batch.resources.clean_kind_count
import org.rafee_m.photo.feature.batch.resources.clean_names
import org.rafee_m.photo.feature.batch.resources.clean_names_dated_copies
import org.rafee_m.photo.feature.batch.resources.clean_names_dated_originals
import org.rafee_m.photo.feature.batch.resources.clean_names_dated_title
import org.rafee_m.photo.feature.batch.resources.clean_names_edit
import org.rafee_m.photo.feature.batch.resources.clean_place
import org.rafee_m.photo.feature.batch.resources.clean_save
import org.rafee_m.photo.feature.batch.resources.clean_save_heading
import org.rafee_m.photo.feature.batch.resources.clean_what
import org.rafee_m.photo.feature.batch.resources.clean_what_heading
import org.rafee_m.photo.feature.batch.resources.kind_video
import org.rafee_m.photo.feature.batch.resources.kind_video_summary
import org.rafee_m.photo.feature.batch.resources.rename_example

/** What goes: one of three ways, and with "Choose" a switch per kind that says how many photos have it. */
@Composable
internal fun WhatToRemove(state: CleanState, form: CleanForm, onChange: ((CleanForm) -> CleanForm) -> Unit) {
    Column {
        SettingsHeading(stringResource(Res.string.clean_what_heading))
        SettingsGroup {
            SettingsSegmented(
                title = stringResource(Res.string.clean_what),
                summary = stringResource(form.what.explanation),
                icon = Icons.Rounded.LocationOff,
                options = WhatGoes.entries,
                selected = form.what,
                label = { stringResource(it.label) },
                onSelect = { what -> onChange { it.copy(what = what) } },
                optionTag = { BatchTestTags.choice(it.name) },
            )
            if (form.what == WhatGoes.CHOOSE) {
                MetadataKind.entries.forEach { kind ->
                    SettingsSwitch(
                        title = stringResource(kind.label),
                        summary = counted(stringResource(kind.explanation), state.counts.getValue(kind)),
                        icon = kind.icon,
                        checked = kind in form.kinds,
                        onCheckedChange = { on ->
                            onChange { it.copy(kinds = if (on) it.kinds + kind else it.kinds - kind) }
                        },
                        modifier = Modifier.testTag(BatchTestTags.kind(kind.name)),
                    )
                }
                SettingsSwitch(
                    title = stringResource(Res.string.kind_video),
                    summary = counted(stringResource(Res.string.kind_video_summary), state.hiddenVideos),
                    icon = Icons.Rounded.MotionPhotosOn,
                    checked = form.hiddenVideo,
                    onCheckedChange = { on -> onChange { it.copy(hiddenVideo = on) } },
                    modifier = Modifier.testTag(BatchTestTags.CLEAN_VIDEO),
                )
            }
        }
        Text(
            stringResource(Res.string.clean_kept),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 8.dp),
        )
    }
}

private val MetadataKind.icon: ImageVector
    get() = when (this) {
        MetadataKind.LOCATION -> Icons.Rounded.LocationOn
        MetadataKind.DATE -> Icons.Rounded.Event
        MetadataKind.CAMERA -> Icons.Rounded.CameraAlt
        MetadataKind.PEOPLE -> Icons.Rounded.Person
        MetadataKind.OTHER -> Icons.Rounded.MoreHoriz
    }

@Composable
private fun counted(summary: String, photos: Int): String =
    pluralStringResource(Res.plurals.clean_kind_count, photos, summary, photos)

/** Copies or the originals, and for copies where they go and what they are called. */
@Composable
internal fun HowToSave(state: CleanState, form: CleanForm, actions: CleanActions, onNames: () -> Unit) {
    Column {
        SettingsHeading(stringResource(Res.string.clean_save_heading))
        SettingsGroup {
            SettingsSegmented(
                title = stringResource(Res.string.clean_save),
                summary = stringResource(form.saveAs.explanation),
                icon = Icons.Rounded.SaveAs,
                options = SaveAs.entries,
                selected = form.saveAs,
                label = { it?.let { choice -> stringResource(choice.label) }.orEmpty() },
                onSelect = { choice -> actions.onChange { it.copy(saveAs = choice) } },
                optionTag = { BatchTestTags.choice(it?.name.orEmpty()) },
            )
            if (form.saveAs == SaveAs.COPIES) Copies(state, form, actions, onNames)
            DatedNames(state, form)
            if (form.saveAs != null) {
                SettingsSwitch(
                    title = stringResource(Res.string.clean_keep_date),
                    summary = stringResource(
                        if (form.keepDate) Res.string.clean_keep_date_on else Res.string.clean_keep_date_off,
                    ),
                    icon = Icons.Rounded.History,
                    checked = form.keepDate,
                    onCheckedChange = { on -> actions.onChange { it.copy(keepDate = on) } },
                    modifier = Modifier.testTag(BatchTestTags.CLEAN_KEEP_DATE),
                )
            }
        }
    }
}

@Composable
private fun Copies(state: CleanState, form: CleanForm, actions: CleanActions, onNames: () -> Unit) {
    SettingsSegmented(
        title = stringResource(Res.string.clean_place),
        icon = Icons.Rounded.FolderCopy,
        options = CopyPlace.entries,
        selected = form.place,
        label = { stringResource(it.label) },
        onSelect = { place -> actions.onChange { it.copy(place = place) } },
        optionTag = { BatchTestTags.choice(it.name) },
    )
    if (form.place == CopyPlace.ONE_FOLDER) {
        SettingsLink(
            title = stringResource(Res.string.clean_folder),
            summary = folderLabel(form.folder),
            icon = Icons.Rounded.Folder,
            onClick = actions.onPickFolder,
            modifier = Modifier.testTag(BatchTestTags.CLEAN_FOLDER),
        )
    }
    val example = state.plan?.items?.firstOrNull { it.newName != it.file.name }?.takeIf { state.isPlanned }
        ?.let { stringResource(Res.string.rename_example, it.file.name, it.newName) }
    SettingsSegmented(
        title = stringResource(Res.string.clean_names),
        summary = example,
        icon = Icons.Rounded.DriveFileRenameOutline,
        options = CopyNames.entries,
        selected = form.names,
        label = { stringResource(it.label) },
        onSelect = { names -> actions.onChange { it.copy(names = names) } },
        optionTag = { BatchTestTags.choice(it.name) },
    )
    if (form.names == CopyNames.NEW) {
        SettingsLink(
            title = state.nameForm.pattern,
            summary = stringResource(Res.string.clean_names_edit),
            onClick = onNames,
            modifier = Modifier.testTag(BatchTestTags.CLEAN_NAMES),
        )
    }
}

/** A photo without its date is still told by its name, if that is made of the date. */
@Composable
private fun DatedNames(state: CleanState, form: CleanForm) {
    if (MetadataKind.DATE !in form.choice.kinds) return
    val (text: PluralStringResource, count) = when (form.saveAs) {
        SaveAs.COPIES -> Res.plurals.clean_names_dated_copies to (state.plan?.dated?.takeIf { state.isPlanned } ?: 0)
        SaveAs.REPLACE -> Res.plurals.clean_names_dated_originals to state.datedOriginals
        null -> return
    }
    if (count > 0) {
        SettingsInfo(
            title = stringResource(Res.string.clean_names_dated_title),
            summary = pluralStringResource(text, count, count),
            icon = Icons.Rounded.Info,
        )
    }
}
