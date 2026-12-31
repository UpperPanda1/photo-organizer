package org.rafee_m.photo.feature.batch.clean

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.component.DelayedProgress
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.hiddenWhile
import org.rafee_m.photo.feature.batch.rename.RenameActions
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.batch_back
import org.rafee_m.photo.feature.batch.resources.batch_cancel
import org.rafee_m.photo.feature.batch.resources.clean_ask_body
import org.rafee_m.photo.feature.batch.resources.clean_ask_title
import org.rafee_m.photo.feature.batch.resources.clean_ask_yes
import org.rafee_m.photo.feature.batch.resources.clean_bar_bad_names
import org.rafee_m.photo.feature.batch.resources.clean_bar_beside
import org.rafee_m.photo.feature.batch.resources.clean_bar_choose_save
import org.rafee_m.photo.feature.batch.resources.clean_bar_copies
import org.rafee_m.photo.feature.batch.resources.clean_bar_no_kind
import org.rafee_m.photo.feature.batch.resources.clean_bar_no_photo
import org.rafee_m.photo.feature.batch.resources.clean_bar_nothing
import org.rafee_m.photo.feature.batch.resources.clean_bar_replace
import org.rafee_m.photo.feature.batch.resources.clean_button_copies
import org.rafee_m.photo.feature.batch.resources.clean_button_idle
import org.rafee_m.photo.feature.batch.resources.clean_button_replace
import org.rafee_m.photo.feature.batch.resources.clean_looking
import org.rafee_m.photo.feature.batch.resources.clean_naming
import org.rafee_m.photo.feature.batch.resources.clean_nothing_body
import org.rafee_m.photo.feature.batch.resources.clean_nothing_title
import org.rafee_m.photo.feature.batch.resources.clean_reading
import org.rafee_m.photo.feature.batch.resources.clean_title

/**
 * What goes, how to save it, and what that means for each photo, on one page that follows every change. Stateless but
 * for the page shown over it. [covered]: the folder picker is shown over it.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CleanScreen(
    state: CleanState,
    recent: List<String>,
    actions: CleanActions,
    modifier: Modifier = Modifier,
    covered: Boolean = false,
) {
    val form = state.form
    var names by rememberSaveable { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = names) { names = false }
    Box(modifier) {
        CleanScaffold(
            state = state,
            onBack = actions.onBack,
            // Copies need no question: they change nothing.
            onClean = { if (form?.saveAs == SaveAs.REPLACE) asking = true else actions.onClean() },
            modifier = Modifier.hiddenWhile(names || covered),
        ) { padding ->
            when {
                form == null || state.photos == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                    DelayedProgress()
                }
                state.photos.isEmpty() -> NothingToClean(Modifier.padding(padding))
                // Padded itself, not its content: what is scrolled to for TalkBack or a keyboard must not end up
                // behind the bar at the bottom.
                else -> LazyColumn(Modifier.fillMaxSize().padding(padding).testTag(BatchTestTags.CLEAN_LIST)) {
                    item(key = "what") { WhatToRemove(state, form, actions.onChange) }
                    item(key = "save") { HowToSave(state, form, actions, onNames = { names = true }) }
                    item(key = "photos") { PhotosHeader(state) }
                    items(state.photos, key = { it.path }, contentType = { "photo" }) { photo ->
                        PhotoRow(state, form, photo, actions.onToggle)
                    }
                }
            }
        }
        if (names) {
            CopyNamesPage(
                state = state,
                recent = recent,
                actions = RenameActions(
                    onBack = { names = false },
                    onChange = actions.onChangeNames,
                    onRename = {},
                    sample = actions.sample,
                ),
            )
        }
    }
    if (asking) {
        ReplaceQuestion(
            count = state.count,
            onYes = {
                asking = false
                actions.onClean()
            },
            onClose = { asking = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CleanScaffold(
    state: CleanState,
    onBack: () -> Unit,
    onClean: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.clean_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.batch_back))
                    }
                },
            )
        },
        bottomBar = { if (!state.isLoading && state.photos?.isEmpty() == false) CleanBar(state, onClean) },
        content = content,
    )
}

@Composable
private fun NothingToClean(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Rounded.LocationOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(Res.string.clean_nothing_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.clean_nothing_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** What is still missing or what will happen, above the one button that says exactly what it does. */
@Composable
private fun CleanBar(state: CleanState, onClean: () -> Unit) {
    val reading = state.reading
    val total = state.photos?.size ?: 0
    val progress = when {
        !state.isLooked -> state.looks.size.toFloat() / total
        reading != null -> reading.done.toFloat() / reading.total
        else -> null
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (progress != null) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Text(
                barText(state),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(BatchTestTags.CLEAN_SUMMARY),
            )
            Button(
                onClick = onClean,
                enabled = state.canStart,
                modifier = Modifier.fillMaxWidth().testTag(BatchTestTags.CLEAN_BUTTON),
            ) { Text(buttonText(state)) }
        }
    }
}

@Composable
@Suppress("CyclomaticComplexMethod") // One sentence for each thing that can be missing.
private fun barText(state: CleanState): String {
    val form = state.form
    val reading = state.reading
    val removesNothing = form != null && form.choice.kinds.isEmpty() && !form.choice.hiddenVideo
    return when {
        form == null || !state.isLooked ->
            stringResource(Res.string.clean_looking, state.looks.size, state.photos?.size ?: 0)
        state.chosen.isEmpty() -> stringResource(Res.string.clean_bar_no_photo)
        removesNothing -> stringResource(Res.string.clean_bar_no_kind)
        form.saveAs == null -> stringResource(Res.string.clean_bar_choose_save)
        form.saveAs == SaveAs.REPLACE ->
            stringResource(if (state.count == 0) Res.string.clean_bar_nothing else Res.string.clean_bar_replace)
        state.namesProblem != null -> stringResource(Res.string.clean_bar_bad_names)
        reading != null -> stringResource(Res.string.clean_reading, reading.done, reading.total)
        !state.isPlanned -> stringResource(Res.string.clean_naming)
        form.place == CopyPlace.BESIDE -> stringResource(Res.string.clean_bar_beside)
        else -> stringResource(Res.string.clean_bar_copies, folderLabel(form.folder))
    }
}

@Composable
private fun buttonText(state: CleanState): String = when {
    !state.isLooked || state.count == 0 -> stringResource(Res.string.clean_button_idle)
    state.form?.saveAs == SaveAs.REPLACE ->
        pluralStringResource(Res.plurals.clean_button_replace, state.count, state.count)
    else -> pluralStringResource(Res.plurals.clean_button_copies, state.count, state.count)
}

@Composable
private fun ReplaceQuestion(count: Int, onYes: () -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(pluralStringResource(Res.plurals.clean_ask_title, count, count)) },
        text = { Text(stringResource(Res.string.clean_ask_body)) },
        confirmButton = {
            TextButton(onClick = onYes, modifier = Modifier.testTag(BatchTestTags.CLEAN_CONFIRM)) {
                Text(stringResource(Res.string.clean_ask_yes), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.batch_cancel)) } },
    )
}
