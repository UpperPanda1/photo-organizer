package org.rafee_m.photo.feature.batch.tags

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.NotTaggable
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.component.DelayedProgress
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsLink
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.batch.BottomAction
import org.rafee_m.photo.feature.batch.NothingFound
import org.rafee_m.photo.feature.batch.PhotoRow
import org.rafee_m.photo.feature.batch.PhotosHeader
import org.rafee_m.photo.feature.batch.Small
import org.rafee_m.photo.feature.batch.rememberIsTyping
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.batch_back
import org.rafee_m.photo.feature.batch.resources.batch_tags
import org.rafee_m.photo.feature.batch.resources.clean_bar_no_photo
import org.rafee_m.photo.feature.batch.resources.clean_damaged
import org.rafee_m.photo.feature.batch.resources.clean_looking
import org.rafee_m.photo.feature.batch.resources.clean_looking_at_it
import org.rafee_m.photo.feature.batch.resources.clean_nothing_body
import org.rafee_m.photo.feature.batch.resources.photo_left_out
import org.rafee_m.photo.feature.batch.resources.tags_adds
import org.rafee_m.photo.feature.batch.resources.tags_bar_all
import org.rafee_m.photo.feature.batch.resources.tags_bar_nothing
import org.rafee_m.photo.feature.batch.resources.tags_bar_some
import org.rafee_m.photo.feature.batch.resources.tags_bar_start
import org.rafee_m.photo.feature.batch.resources.tags_button
import org.rafee_m.photo.feature.batch.resources.tags_button_idle
import org.rafee_m.photo.feature.batch.resources.tags_has
import org.rafee_m.photo.feature.batch.resources.tags_has_none
import org.rafee_m.photo.feature.batch.resources.tags_left_alone
import org.rafee_m.photo.feature.batch.resources.tags_not_supported
import org.rafee_m.photo.feature.batch.resources.tags_nothing_title
import org.rafee_m.photo.feature.batch.resources.tags_open
import org.rafee_m.photo.feature.batch.resources.tags_open_undo
import org.rafee_m.photo.feature.batch.resources.tags_removes

/**
 * The tags on the photos and what becomes of them, and below what that means for each photo. Stateless but for what is
 * being typed. [open]: photos changed before the rest was gone on with, whose undo is offered here meanwhile.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsScreen(
    state: TagState,
    recent: List<String>,
    actions: TagsActions,
    modifier: Modifier = Modifier,
    open: Int = 0,
) {
    var text by rememberSaveable { mutableStateOf("") }
    // What the field had when the screen comes back after the app was closed by the system.
    LaunchedEffect(Unit) { actions.onType(text) }
    val onText = { new: String ->
        text = new
        actions.onType(new)
    }
    val form = state.form
    val picked = state.picked
    val hasPhotos = !state.isLoading && picked.photos?.isEmpty() == false
    // While typing on a small phone, the keyboard and the bar would leave no room for the field.
    val isTyping by rememberIsTyping()
    Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.batch_tags)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.batch_back))
                    }
                },
            )
        },
        bottomBar = { if (hasPhotos && !isTyping) TagsBar(state, actions.onStart) },
    ) { padding ->
        when {
            form == null || picked.photos == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                DelayedProgress()
            }
            picked.photos.isEmpty() -> NothingFound(
                Icons.Rounded.Sell,
                Res.string.tags_nothing_title,
                Res.string.clean_nothing_body,
                Modifier.padding(padding),
            )
            // Padded itself, not its content: see CleanScreen.
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding).testTag(BatchTestTags.TAGS_LIST)) {
                if (open > 0) item(key = "open") { OpenUndo(open, actions.onUndo) }
                item(key = "tags") { TagChoices(state, form, recent, text, onText, actions) }
                item(key = "photos") { PhotosHeader(leftAlone(picked)) }
                items(picked.photos, key = { it.path }, contentType = { "photo" }) { photo ->
                    TaggedPhotoRow(state, photo, actions.onToggle)
                }
            }
        }
    }
}

@Composable
private fun OpenUndo(open: Int, onUndo: () -> Unit) = SettingsGroup(Modifier.padding(top = 8.dp)) {
    SettingsLink(
        title = stringResource(Res.string.tags_open_undo),
        summary = pluralStringResource(Res.plurals.tags_open, open, open),
        icon = Icons.AutoMirrored.Rounded.Undo,
        opensPage = false,
        onClick = onUndo,
        modifier = Modifier.testTag(BatchTestTags.TAGS_OPEN_UNDO),
    )
}

@Composable
private fun leftAlone(picked: PickedPhotos): String? = if (picked.isLooked && picked.notTaggable > 0) {
    pluralStringResource(Res.plurals.tags_left_alone, picked.notTaggable, picked.notTaggable)
} else {
    null
}

/** One photo: its name, and the tags it gets and loses, or those it has. */
@Composable
private fun TaggedPhotoRow(state: TagState, photo: RenameFile, onToggle: (String) -> Unit) {
    val picked = state.picked
    val look = picked.looks[photo.path]
    val canChoose = look != null && look.problem == null
    val isIn = canChoose && photo.path !in picked.leftOut
    PhotoRow(
        photo = photo,
        title = photo.name,
        showFolder = picked.folders > 1,
        canChoose = canChoose,
        isIn = isIn,
        onToggle = onToggle,
        modifier = Modifier.testTag(BatchTestTags.TAGS_PHOTO),
    ) {
        val change = if (isIn) state.changeOf(photo) else null
        when {
            look == null -> Small(stringResource(Res.string.clean_looking_at_it))
            look.problem == NotTaggable.NOT_SUPPORTED -> Small(stringResource(Res.string.tags_not_supported))
            look.problem != null ->
                Small(stringResource(Res.string.clean_damaged), MaterialTheme.colorScheme.tertiary)
            !isIn -> Small(stringResource(Res.string.photo_left_out))
            change != null -> Column {
                if (change.added.isNotEmpty()) {
                    val added = change.added.listed()
                    Small(stringResource(Res.string.tags_adds, added), MaterialTheme.colorScheme.primary)
                }
                if (change.removed.isNotEmpty()) {
                    val removed = change.removed.listed()
                    Small(stringResource(Res.string.tags_removes, removed), MaterialTheme.colorScheme.error)
                }
            }
            look.tags.isEmpty() -> Small(stringResource(Res.string.tags_has_none))
            else -> Small(stringResource(Res.string.tags_has, look.tags.listed()))
        }
    }
}

private fun List<String>.listed() = joinToString(", ")

@Composable
private fun TagsBar(state: TagState, onStart: () -> Unit) {
    val picked = state.picked
    val total = picked.photos?.size ?: 0
    val count = if (picked.isLooked) state.affected.size else 0
    BottomAction(
        text = when {
            !picked.isLooked -> stringResource(Res.string.clean_looking, picked.looks.size, total)
            picked.chosen.isEmpty() -> stringResource(Res.string.clean_bar_no_photo)
            !state.hasChoice -> stringResource(Res.string.tags_bar_start)
            count == 0 -> stringResource(Res.string.tags_bar_nothing)
            count < picked.chosen.size -> stringResource(Res.string.tags_bar_some)
            else -> stringResource(Res.string.tags_bar_all)
        },
        textTag = BatchTestTags.TAGS_SUMMARY,
        progress = if (picked.isLooked) null else picked.looks.size.toFloat() / total,
        button = if (count == 0) {
            stringResource(Res.string.tags_button_idle)
        } else {
            pluralStringResource(Res.plurals.tags_button, count, count)
        },
        buttonTag = BatchTestTags.TAGS_BUTTON,
        enabled = state.canStart,
        onClick = onStart,
    )
}
