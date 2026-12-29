package org.rafee_m.photo.feature.batch.rename

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.batch.LetterCase
import org.rafee_m.photo.core.batch.NamePattern
import org.rafee_m.photo.core.batch.NoDate
import org.rafee_m.photo.core.batch.NumberRestart
import org.rafee_m.photo.core.batch.PatternResult
import org.rafee_m.photo.core.batch.SameNameStyle
import org.rafee_m.photo.core.batch.patternWords
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.component.SettingsChoice
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsHeading
import org.rafee_m.photo.core.designsystem.component.SettingsSegmented
import org.rafee_m.photo.core.designsystem.component.SettingsSwitch
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.batch_back
import org.rafee_m.photo.feature.batch.resources.batch_cancel
import org.rafee_m.photo.feature.batch.resources.options_by_folder
import org.rafee_m.photo.feature.batch.resources.options_by_folder_summary
import org.rafee_m.photo.feature.batch.resources.options_case
import org.rafee_m.photo.feature.batch.resources.options_extension
import org.rafee_m.photo.feature.batch.resources.options_extension_summary
import org.rafee_m.photo.feature.batch.resources.options_letters
import org.rafee_m.photo.feature.batch.resources.options_no_date
import org.rafee_m.photo.feature.batch.resources.options_numbers
import org.rafee_m.photo.feature.batch.resources.options_restart
import org.rafee_m.photo.feature.batch.resources.options_same_name
import org.rafee_m.photo.feature.batch.resources.options_same_name_summary
import org.rafee_m.photo.feature.batch.resources.options_special
import org.rafee_m.photo.feature.batch.resources.rename_options
import org.rafee_m.photo.feature.batch.resources.set_case
import org.rafee_m.photo.feature.batch.resources.set_no_date
import org.rafee_m.photo.feature.batch.resources.set_same_name

/** The choices most renames leave alone, on a page over the rename screen; only those that can matter now. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RenameOptions(
    form: RenameForm,
    severalFolders: Boolean,
    onChange: ((RenameForm) -> RenameForm) -> Unit,
    onClose: () -> Unit,
) {
    val pattern = (NamePattern.parse(form.pattern) as? PatternResult.Valid)?.pattern
    Scaffold(
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.rename_options)) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.batch_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
            if (pattern?.usesNumber == true) Numbers(form, severalFolders, onChange)
            Letters(form, onChange)
            SpecialCases(form, usesDate = pattern?.usesDate == true, onChange)
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * What [form] has on this page that is not as usual, null when nothing: it is remembered from the last rename and
 * changes names, so the rename screen says it. Only what can matter now, as on the page.
 */
@Composable
internal fun chosenOptions(form: RenameForm, severalFolders: Boolean): String? {
    // By the words, so that it stays while the rest of the pattern is half typed.
    val words = patternWords(form.pattern).map { it.word }
    val chosen = buildList {
        if ("number" in words) {
            form.restart.inWords?.let { add(stringResource(it)) }
            if (severalFolders && form.order.byFolder) add(stringResource(Res.string.options_by_folder))
        }
        if (form.letterCase != LetterCase.KEEP) {
            add(stringResource(Res.string.set_case, stringResource(form.letterCase.label)))
        }
        if (form.lowercaseExtension) add(stringResource(Res.string.options_extension))
        if (form.sameName != SameNameStyle.UNDERSCORE) {
            add(stringResource(Res.string.set_same_name, stringResource(form.sameName.label)))
        }
        val usesDate = "date" in words || "time" in words
        if (usesDate && form.noDate == NoDate.LEAVE_OUT) add(stringResource(Res.string.set_no_date))
    }
    return chosen.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
private fun Numbers(form: RenameForm, severalFolders: Boolean, onChange: ((RenameForm) -> RenameForm) -> Unit) {
    SettingsHeading(stringResource(Res.string.options_numbers))
    SettingsGroup {
        SettingsChoice(
            title = stringResource(Res.string.options_restart),
            icon = Icons.Rounded.RestartAlt,
            options = NumberRestart.entries,
            selected = form.restart,
            label = { stringResource(it.label) },
            onSelect = { choice -> onChange { it.copy(restart = choice) } },
            cancelLabel = stringResource(Res.string.batch_cancel),
            optionTag = { BatchTestTags.choice(it.name) },
            modifier = Modifier.testTag(BatchTestTags.RESTART),
        )
        if (severalFolders) {
            SettingsSwitch(
                title = stringResource(Res.string.options_by_folder),
                summary = stringResource(Res.string.options_by_folder_summary),
                icon = Icons.Rounded.Folder,
                checked = form.order.byFolder,
                onCheckedChange = { on -> onChange { it.copy(order = it.order.copy(byFolder = on)) } },
                modifier = Modifier.testTag(BatchTestTags.BY_FOLDER),
            )
        }
    }
}

@Composable
private fun Letters(form: RenameForm, onChange: ((RenameForm) -> RenameForm) -> Unit) {
    SettingsHeading(stringResource(Res.string.options_letters))
    SettingsGroup {
        SettingsSegmented(
            title = stringResource(Res.string.options_case),
            icon = Icons.Rounded.TextFields,
            options = LetterCase.entries,
            selected = form.letterCase,
            label = { stringResource(it.label) },
            onSelect = { choice -> onChange { it.copy(letterCase = choice) } },
            optionTag = { BatchTestTags.choice(it.name) },
        )
        SettingsSwitch(
            title = stringResource(Res.string.options_extension),
            summary = stringResource(Res.string.options_extension_summary),
            icon = Icons.Rounded.Image,
            checked = form.lowercaseExtension,
            onCheckedChange = { on -> onChange { it.copy(lowercaseExtension = on) } },
            modifier = Modifier.testTag(BatchTestTags.EXTENSION),
        )
    }
}

@Composable
private fun SpecialCases(form: RenameForm, usesDate: Boolean, onChange: ((RenameForm) -> RenameForm) -> Unit) {
    SettingsHeading(stringResource(Res.string.options_special))
    SettingsGroup {
        SettingsSegmented(
            title = stringResource(Res.string.options_same_name),
            summary = stringResource(Res.string.options_same_name_summary),
            icon = Icons.Rounded.ContentCopy,
            options = SameNameStyle.entries,
            selected = form.sameName,
            label = { stringResource(it.label) },
            onSelect = { choice -> onChange { it.copy(sameName = choice) } },
            optionTag = { BatchTestTags.choice(it.name) },
        )
        if (usesDate) {
            SettingsChoice(
                title = stringResource(Res.string.options_no_date),
                icon = Icons.Rounded.EventBusy,
                options = NoDate.entries,
                selected = form.noDate,
                label = { stringResource(it.label) },
                onSelect = { choice -> onChange { it.copy(noDate = choice) } },
                cancelLabel = stringResource(Res.string.batch_cancel),
                optionTag = { BatchTestTags.choice(it.name) },
                modifier = Modifier.testTag(BatchTestTags.NO_DATE),
            )
        }
    }
}
