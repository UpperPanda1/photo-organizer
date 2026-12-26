package org.rafee_m.photo.feature.dedup.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.BurstMode
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoSizeSelectSmall
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.dedup.KeeperRule
import org.rafee_m.photo.core.dedup.ScreenshotRule
import org.rafee_m.photo.core.dedup.SimilarityLevel
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.component.SettingsChoice
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsHeading
import org.rafee_m.photo.core.designsystem.component.SettingsInfo
import org.rafee_m.photo.core.designsystem.component.SettingsLink
import org.rafee_m.photo.core.designsystem.component.SettingsSegmented
import org.rafee_m.photo.core.designsystem.component.SettingsSwitch
import org.rafee_m.photo.core.media.formatSize
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.DedupLimits
import org.rafee_m.photo.feature.dedup.PhotoSort
import org.rafee_m.photo.feature.dedup.SetSort
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_back
import org.rafee_m.photo.feature.dedup.resources.dedup_cancel
import org.rafee_m.photo.feature.dedup.resources.dedup_minutes
import org.rafee_m.photo.feature.dedup.resources.dedup_seconds
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_any_size
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_camera_folder
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_camera_folder_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_clear
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_clear_body
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_clear_confirm
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_edited
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_edited_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_exact
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_exact_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_first_rule
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_hidden
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_hidden_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_how_alike
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_keep
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_level
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_locations
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_locations_none
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_mark_exact
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_mark_exact_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_mark_suggestions
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_mark_suggestions_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_min_size
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_reset
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_reset_body
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_reset_confirm
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_reset_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_results
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_rotations
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_rotations_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_saved
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_saved_count
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_scene
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_scene_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_screenshots
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_screenshots_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_similar
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_similar_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_sort_in_set
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_sort_sets
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_span
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_title
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_what
import org.rafee_m.photo.feature.dedup.resources.dedup_settings_where

/** A change to the options, applied to the stored ones in one write. */
typealias DedupConfigChange = ((DedupConfig) -> DedupConfig) -> Unit

private const val SECONDS_PER_MINUTE = 60

/**
 * Settings → Find Duplicates: every option in five groups, the saved scan data ([savedCount] files; null while
 * unknown) with Clear, and Reset. Each control changes exactly its option. [searchLocations] are the predefined search
 * locations (null while being read); their own page chooses them.
 */
@Suppress("LongParameterList") // The options, two lists shown and one callback per action.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DedupSettingsScreen(
    config: DedupConfig,
    savedCount: Int?,
    searchLocations: List<String>?,
    onOpenSearchLocations: () -> Unit,
    onBack: () -> Unit,
    onChange: DedupConfigChange,
    onClearSaved: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirm by rememberSaveable { mutableStateOf<Confirm?>(null) }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.dedup_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.dedup_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
            WhereToLook(config, searchLocations, onOpenSearchLocations, onChange)
            WhatToFind(config, onChange)
            HowAlike(config, onChange)
            WhichToKeep(config, onChange)
            Results(config, onChange)
            SettingsHeading(stringResource(Res.string.dedup_settings_saved))
            SettingsGroup {
                SettingsLink(
                    title = stringResource(Res.string.dedup_settings_clear),
                    summary = savedCount?.let { stringResource(Res.string.dedup_settings_saved_count, it) },
                    icon = Icons.Rounded.Storage,
                    onClick = { confirm = Confirm.CLEAR },
                    opensPage = false,
                    modifier = Modifier.testTag(DedupSettingsTestTags.CLEAR),
                )
            }
            Spacer(Modifier.height(16.dp))
            SettingsGroup {
                SettingsLink(
                    title = stringResource(Res.string.dedup_settings_reset),
                    summary = stringResource(Res.string.dedup_settings_reset_summary),
                    icon = Icons.Rounded.RestartAlt,
                    onClick = { confirm = Confirm.RESET },
                    opensPage = false,
                    modifier = Modifier.testTag(DedupSettingsTestTags.RESET),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    confirm?.let { which ->
        ConfirmDialog(which, onDismiss = { confirm = null }) {
            confirm = null
            if (which == Confirm.CLEAR) onClearSaved() else onReset()
        }
    }
}

private enum class Confirm { CLEAR, RESET }

@Composable
private fun WhereToLook(
    config: DedupConfig,
    searchLocations: List<String>?,
    onOpenSearchLocations: () -> Unit,
    onChange: DedupConfigChange,
) {
    SettingsHeading(stringResource(Res.string.dedup_settings_where))
    SettingsGroup {
        SettingsLink(
            title = stringResource(Res.string.dedup_settings_locations),
            // Nothing until the list is read, so "None" never shows for a moment.
            summary = searchLocations?.joinToString { it.substringAfterLast('/') }
                ?.ifEmpty { stringResource(Res.string.dedup_settings_locations_none) },
            icon = Icons.Rounded.FolderSpecial,
            onClick = onOpenSearchLocations,
            modifier = Modifier.testTag(DedupSettingsTestTags.SEARCH_LOCATIONS),
        )
        SettingsSwitch(
            title = stringResource(Res.string.dedup_settings_hidden),
            summary = stringResource(Res.string.dedup_settings_hidden_summary),
            icon = Icons.Rounded.VisibilityOff,
            checked = config.includeHidden,
            onCheckedChange = { on -> onChange { it.copy(includeHidden = on) } },
            modifier = Modifier.testTag(DedupSettingsTestTags.HIDDEN),
        )
        SettingsChoice(
            title = stringResource(Res.string.dedup_settings_min_size),
            icon = Icons.Rounded.PhotoSizeSelectSmall,
            options = DedupLimits.minSizes,
            selected = config.minSizeBytes,
            label = { if (it == 0L) stringResource(Res.string.dedup_settings_any_size) else formatSize(it) },
            onSelect = { size -> onChange { it.copy(minSizeBytes = size) } },
            cancelLabel = stringResource(Res.string.dedup_cancel),
            optionTag = { "${DedupSettingsTestTags.MIN_SIZE}_$it" },
            modifier = Modifier.testTag(DedupSettingsTestTags.MIN_SIZE),
        )
    }
}

@Composable
private fun WhatToFind(config: DedupConfig, onChange: DedupConfigChange) {
    SettingsHeading(stringResource(Res.string.dedup_settings_what))
    SettingsGroup {
        SettingsInfo(
            stringResource(Res.string.dedup_settings_exact),
            stringResource(Res.string.dedup_settings_exact_summary),
            icon = Icons.Rounded.ContentCopy,
        )
        Switch(
            Res.string.dedup_settings_similar,
            Res.string.dedup_settings_similar_summary,
            Icons.Rounded.Compare,
            config.findSimilar,
            DedupSettingsTestTags.SIMILAR,
        ) { on -> onChange { it.copy(findSimilar = on) } }
        Switch(
            Res.string.dedup_settings_edited,
            Res.string.dedup_settings_edited_summary,
            Icons.Rounded.Edit,
            config.findEdited,
            DedupSettingsTestTags.EDITED,
        ) { on -> onChange { it.copy(findEdited = on) } }
        Switch(
            Res.string.dedup_settings_scene,
            Res.string.dedup_settings_scene_summary,
            Icons.Rounded.BurstMode,
            config.findScene,
            DedupSettingsTestTags.SCENE,
        ) { on -> onChange { it.copy(findScene = on) } }
        Switch(
            Res.string.dedup_settings_rotations,
            Res.string.dedup_settings_rotations_summary,
            Icons.Rounded.Flip,
            config.rotations,
            DedupSettingsTestTags.ROTATIONS,
        ) { on -> onChange { it.copy(rotations = on) } }
        SettingsSegmented(
            title = stringResource(Res.string.dedup_settings_screenshots),
            summary = stringResource(Res.string.dedup_settings_screenshots_summary),
            icon = Icons.Rounded.Screenshot,
            options = ScreenshotRule.entries,
            selected = config.screenshots,
            label = { stringResource(it.label) },
            onSelect = { rule -> onChange { it.copy(screenshots = rule) } },
            enabled = config.findSimilar,
            optionTag = { DedupSettingsTestTags.option(DedupSettingsTestTags.SCREENSHOTS, it) },
            modifier = Modifier.testTag(DedupSettingsTestTags.SCREENSHOTS),
        )
    }
}

@Composable
private fun HowAlike(config: DedupConfig, onChange: DedupConfigChange) {
    SettingsHeading(stringResource(Res.string.dedup_settings_how_alike))
    SettingsGroup {
        SettingsSegmented(
            title = stringResource(Res.string.dedup_settings_level),
            icon = Icons.Rounded.Tune,
            options = SimilarityLevel.entries,
            selected = config.level,
            label = { stringResource(it.label) },
            onSelect = { level -> onChange { it.copy(level = level) } },
            enabled = config.findSimilar,
            optionTag = { DedupSettingsTestTags.option(DedupSettingsTestTags.LEVEL, it) },
            modifier = Modifier.testTag(DedupSettingsTestTags.LEVEL),
        )
        SettingsChoice(
            title = stringResource(Res.string.dedup_settings_span),
            icon = Icons.Rounded.Timer,
            options = DedupLimits.sceneSpans,
            selected = config.sceneSpanSeconds,
            label = { spanText(it) },
            onSelect = { span -> onChange { it.copy(sceneSpanSeconds = span) } },
            cancelLabel = stringResource(Res.string.dedup_cancel),
            optionTag = { "${DedupSettingsTestTags.SPAN}_$it" },
            modifier = Modifier.testTag(DedupSettingsTestTags.SPAN),
        )
    }
}

@Composable
private fun WhichToKeep(config: DedupConfig, onChange: DedupConfigChange) {
    SettingsHeading(stringResource(Res.string.dedup_settings_keep))
    SettingsGroup {
        Switch(
            Res.string.dedup_settings_camera_folder,
            Res.string.dedup_settings_camera_folder_summary,
            Icons.Rounded.PhotoCamera,
            config.preferCameraFolder,
            DedupSettingsTestTags.CAMERA_FOLDER,
        ) { on -> onChange { it.copy(preferCameraFolder = on) } }
        SettingsChoice(
            title = stringResource(Res.string.dedup_settings_first_rule),
            icon = Icons.Rounded.Star,
            options = KeeperRule.entries,
            selected = config.firstRule,
            label = { stringResource(it.label) },
            onSelect = { rule -> onChange { it.copy(firstRule = rule) } },
            cancelLabel = stringResource(Res.string.dedup_cancel),
            optionTag = { DedupSettingsTestTags.option(DedupSettingsTestTags.FIRST_RULE, it) },
            modifier = Modifier.testTag(DedupSettingsTestTags.FIRST_RULE),
        )
    }
}

@Composable
private fun Results(config: DedupConfig, onChange: DedupConfigChange) {
    SettingsHeading(stringResource(Res.string.dedup_settings_results))
    SettingsGroup {
        SettingsSegmented(
            title = stringResource(Res.string.dedup_settings_sort_sets),
            icon = Icons.AutoMirrored.Rounded.Sort,
            options = SetSort.entries,
            selected = config.sortSets,
            label = { stringResource(it.label) },
            onSelect = { sort -> onChange { it.copy(sortSets = sort) } },
            optionTag = { DedupSettingsTestTags.option(DedupSettingsTestTags.SORT_SETS, it) },
            modifier = Modifier.testTag(DedupSettingsTestTags.SORT_SETS),
        )
        SettingsChoice(
            title = stringResource(Res.string.dedup_settings_sort_in_set),
            icon = Icons.Rounded.SwapVert,
            options = PhotoSort.entries,
            selected = config.sortInSet,
            label = { stringResource(it.label) },
            onSelect = { sort -> onChange { it.copy(sortInSet = sort) } },
            cancelLabel = stringResource(Res.string.dedup_cancel),
            optionTag = { DedupSettingsTestTags.option(DedupSettingsTestTags.SORT_IN_SET, it) },
            modifier = Modifier.testTag(DedupSettingsTestTags.SORT_IN_SET),
        )
        Switch(
            Res.string.dedup_settings_mark_exact,
            Res.string.dedup_settings_mark_exact_summary,
            Icons.Rounded.DeleteSweep,
            config.markExactCopies,
            DedupSettingsTestTags.MARK_EXACT,
        ) { on -> onChange { it.copy(markExactCopies = on) } }
        Switch(
            Res.string.dedup_settings_mark_suggestions,
            Res.string.dedup_settings_mark_suggestions_summary,
            Icons.Rounded.Checklist,
            config.markSuggestions,
            DedupSettingsTestTags.MARK_SUGGESTIONS,
        ) { on -> onChange { it.copy(markSuggestions = on) } }
    }
}

/** A switch row with its title, summary, icon and tag. */
@Composable
private fun Switch(
    title: StringResource,
    summary: StringResource,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingsSwitch(
        title = stringResource(title),
        summary = stringResource(summary),
        icon = icon,
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.testTag(tag),
    )
}

@Composable
private fun spanText(seconds: Int): String = if (seconds < SECONDS_PER_MINUTE) {
    stringResource(Res.string.dedup_seconds, seconds)
} else {
    stringResource(Res.string.dedup_minutes, seconds / SECONDS_PER_MINUTE)
}

@Composable
private fun ConfirmDialog(which: Confirm, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val clear = which == Confirm.CLEAR
    val title = if (clear) Res.string.dedup_settings_clear else Res.string.dedup_settings_reset
    val body = if (clear) Res.string.dedup_settings_clear_body else Res.string.dedup_settings_reset_body
    val confirm = if (clear) Res.string.dedup_settings_clear_confirm else Res.string.dedup_settings_reset_confirm
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(body)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(DedupSettingsTestTags.CONFIRM)) {
                Text(stringResource(confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.dedup_cancel)) } },
    )
}
