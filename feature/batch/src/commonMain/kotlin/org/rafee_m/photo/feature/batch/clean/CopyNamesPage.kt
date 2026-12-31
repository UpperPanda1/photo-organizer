package org.rafee_m.photo.feature.batch.clean

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.hiddenWhile
import org.rafee_m.photo.feature.batch.rename.FormAndPreview
import org.rafee_m.photo.feature.batch.rename.HelpDialog
import org.rafee_m.photo.feature.batch.rename.RenameActions
import org.rafee_m.photo.feature.batch.rename.RenameOptions
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.batch_back
import org.rafee_m.photo.feature.batch.resources.clean_names_page
import org.rafee_m.photo.feature.batch.resources.rename_help

/** The rename tool's form and preview for the names of the copies: same words, order, numbering and options. */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun CopyNamesPage(state: CleanState, recent: List<String>, actions: RenameActions) {
    var options by rememberSaveable { mutableStateOf(false) }
    var help by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = options) { options = false }
    Box {
        Scaffold(
            modifier = Modifier.imePadding().hiddenWhile(options),
            topBar = {
                TopAppBar(
                    title = { BarTitle(stringResource(Res.string.clean_names_page)) },
                    navigationIcon = {
                        IconButton(onClick = actions.onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.batch_back))
                        }
                    },
                    actions = {
                        IconButton(onClick = { help = true }, modifier = Modifier.testTag(BatchTestTags.HELP)) {
                            Icon(Icons.AutoMirrored.Rounded.HelpOutline, stringResource(Res.string.rename_help))
                        }
                    },
                )
            },
        ) { padding ->
            FormAndPreview(state.forNamesPage(), state.nameForm, recent, actions, { options = true }, padding)
        }
        if (options) {
            RenameOptions(state.nameForm, state.folders > 1, actions.onChange, onClose = { options = false })
        }
    }
    if (help) HelpDialog(onClose = { help = false })
}
