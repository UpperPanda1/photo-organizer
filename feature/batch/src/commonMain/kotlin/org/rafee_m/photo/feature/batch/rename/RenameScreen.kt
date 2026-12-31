package org.rafee_m.photo.feature.batch.rename

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.component.DelayedProgress
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.hiddenWhile
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.batch_back
import org.rafee_m.photo.feature.batch.resources.rename_all_left_out
import org.rafee_m.photo.feature.batch.resources.rename_button
import org.rafee_m.photo.feature.batch.resources.rename_button_idle
import org.rafee_m.photo.feature.batch.resources.rename_files_changed
import org.rafee_m.photo.feature.batch.resources.rename_help
import org.rafee_m.photo.feature.batch.resources.rename_left_out
import org.rafee_m.photo.feature.batch.resources.rename_none_change
import org.rafee_m.photo.feature.batch.resources.rename_not_valid
import org.rafee_m.photo.feature.batch.resources.rename_nothing_body
import org.rafee_m.photo.feature.batch.resources.rename_nothing_title
import org.rafee_m.photo.feature.batch.resources.rename_reading
import org.rafee_m.photo.feature.batch.resources.rename_some_change
import org.rafee_m.photo.feature.batch.resources.rename_title
import org.rafee_m.photo.feature.batch.resources.rename_working

/** The page shown over the form. */
private enum class Page { FORM, OPTIONS }

/**
 * How the picked files will be named: the pattern with its words and their options, and every new name below it,
 * following each change. Stateless but for what is being typed.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun RenameScreen(state: RenameState, recent: List<String>, actions: RenameActions, modifier: Modifier = Modifier) {
    val form = state.form
    var page by rememberSaveable { mutableStateOf(Page.FORM) }
    var help by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = page == Page.OPTIONS) { page = Page.FORM }
    Box(modifier) {
        RenameScaffold(
            state = state,
            onBack = actions.onBack,
            onHelp = { help = true },
            onRename = actions.onRename,
            modifier = Modifier.hiddenWhile(page != Page.FORM),
        ) { padding ->
            when {
                form == null || state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                    DelayedProgress()
                }
                state.files == 0 -> NothingToRename(Modifier.padding(padding))
                else -> FormAndPreview(state, form, recent, actions, { page = Page.OPTIONS }, padding)
            }
        }
        if (page == Page.OPTIONS && form != null) {
            RenameOptions(form, state.folders > 1, actions.onChange, onClose = { page = Page.FORM })
        }
    }
    if (help) HelpDialog(onClose = { help = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RenameScaffold(
    state: RenameState,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onRename: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    // While typing on a small phone, the keyboard and the bar would leave no room for the field.
    val keyboard = WindowInsets.ime
    val density = LocalDensity.current
    val typing by remember(keyboard, density) { derivedStateOf { keyboard.getBottom(density) > 0 } }
    Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.rename_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.batch_back))
                    }
                },
                actions = {
                    IconButton(onClick = onHelp, modifier = Modifier.testTag(BatchTestTags.HELP)) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, stringResource(Res.string.rename_help))
                    }
                },
            )
        },
        bottomBar = { if (!state.isLoading && state.files > 0 && !typing) RenameBar(state, onRename) },
        content = content,
    )
}

@Composable
private fun NothingToRename(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Rounded.DriveFileRenameOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(Res.string.rename_nothing_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.rename_nothing_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** How many files change, or what is still being done, above the one button that says exactly what it does. */
@Composable
private fun RenameBar(state: RenameState, onRename: () -> Unit) {
    val renamed = state.preview?.renamed ?: 0
    val reading = state.reading
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (reading != null) {
                LinearProgressIndicator(
                    progress = { reading.done.toFloat() / reading.total },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            // Here, not in the list: that can be scrolled to anywhere when the button is tapped.
            if (state.filesChanged) {
                Text(
                    stringResource(Res.string.rename_files_changed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    // TalkBack reads it out: else a tap on Rename seems to do nothing.
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Text(
                summary(state),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(BatchTestTags.SUMMARY),
            )
            Button(
                onClick = onRename,
                enabled = state.canRename,
                modifier = Modifier.fillMaxWidth().testTag(BatchTestTags.RENAME),
            ) {
                Text(
                    if (renamed == 0 || state.problem != null) {
                        stringResource(Res.string.rename_button_idle)
                    } else {
                        pluralStringResource(Res.plurals.rename_button, renamed, renamed)
                    },
                )
            }
        }
    }
}

/** What is still missing, or how many of the files that are not left out get another name. */
@Composable
private fun summary(state: RenameState): String {
    val renamed = state.preview?.renamed ?: 0
    val reading = state.reading
    return when {
        state.problem != null -> stringResource(Res.string.rename_not_valid)
        reading != null -> stringResource(Res.string.rename_reading, reading.done, reading.total)
        state.preview == null -> stringResource(Res.string.rename_working)
        state.chosen == 0 -> stringResource(Res.string.rename_all_left_out)
        else -> {
            val names = if (renamed == 0) {
                stringResource(Res.string.rename_none_change)
            } else {
                stringResource(Res.string.rename_some_change, renamed, state.chosen)
            }
            val leftOut = state.leftOut.size
            if (leftOut == 0) names else "$names ${stringResource(Res.string.rename_left_out, leftOut)}"
        }
    }
}
