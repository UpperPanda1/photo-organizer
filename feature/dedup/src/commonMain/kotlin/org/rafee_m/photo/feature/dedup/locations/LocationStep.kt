package org.rafee_m.photo.feature.dedup.locations

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.component.SectionBarLayout
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsRowSurface
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_back
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_remove
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_title
import org.rafee_m.photo.feature.dedup.resources.dedup_save
import org.rafee_m.photo.feature.dedup.resources.dedup_step_empty
import org.rafee_m.photo.feature.dedup.resources.dedup_step_find
import org.rafee_m.photo.feature.dedup.resources.dedup_step_intro
import org.rafee_m.photo.feature.dedup.resources.dedup_step_intro_nothing_picked
import org.rafee_m.photo.feature.dedup.resources.dedup_step_not_saved
import org.rafee_m.photo.feature.dedup.resources.dedup_step_section
import org.rafee_m.photo.feature.dedup.resources.dedup_step_select_all
import org.rafee_m.photo.feature.dedup.resources.dedup_step_skip
import org.rafee_m.photo.feature.dedup.resources.dedup_step_unselect_all

/**
 * A new scan's step after the picker: the predefined search locations, unticked at first, with Select all / Unselect
 * all on the list's bar. A folder no longer there says so and cannot be ticked. Remove one or add folders, then Save
 * (top bar, while the list differs from the stored one) keeps the change for every scan. The button checks [picked]
 * and the ticked locations; with none ticked it says "Skip" (only what was picked), and with nothing picked or ticked
 * it waits. [notSaved]: the scan could not be saved, said above the button. Stateless.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationStep(
    state: LocationStepState,
    picked: List<String>,
    starting: Boolean,
    actions: LocationStepActions,
    modifier: Modifier = Modifier,
    notSaved: Boolean = false,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.dedup_locations_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.dedup_back))
                    }
                },
                actions = {
                    if (state.changed) {
                        TextButton(
                            onClick = actions.onSave,
                            modifier = Modifier.testTag(SearchLocationsTestTags.SAVE),
                        ) { Text(stringResource(Res.string.dedup_save)) }
                    }
                },
            )
        },
        bottomBar = { StartBar(state.startButton(picked), starting, notSaved, actions.onStart) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            Text(
                stringResource(
                    if (picked.isEmpty()) Res.string.dedup_step_intro_nothing_picked else Res.string.dedup_step_intro,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
            )
            ListBar(state, actions.onTickAll)
            if (state.locations.isEmpty()) {
                Text(
                    stringResource(Res.string.dedup_step_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 32.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                )
            } else {
                SettingsGroup {
                    state.locations.forEach { location ->
                        key(location.path) { LocationRow(location, actions) }
                    }
                }
            }
            AddFoldersRow(actions.onAdd)
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** The list's title (a heading) with its count, and Select all / Unselect all when it has locations. */
@Composable
private fun ListBar(state: LocationStepState, onTickAll: (Boolean) -> Unit) {
    SectionBarLayout(
        modifier = Modifier.fillMaxWidth().padding(start = 32.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        title = {
            Text(
                stringResource(Res.string.dedup_step_section, state.locations.size),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                // The same height as a bar with a button, so the list does not move when the button comes.
                modifier = Modifier.minimumInteractiveComponentSize().semantics { heading() },
            )
        },
        actions = {
            if (state.canTick) {
                val all = state.allTicked
                TextButton(
                    onClick = { onTickAll(!all) },
                    modifier = Modifier.testTag(SearchLocationsTestTags.SELECT_ALL),
                ) {
                    val label = if (all) Res.string.dedup_step_unselect_all else Res.string.dedup_step_select_all
                    Text(stringResource(label), maxLines = 1)
                }
            }
        },
    )
}

/** One location: the whole row ticks it (one checkbox for TalkBack); its name and path; a cross removes it. */
@Composable
private fun LocationRow(location: StepLocation, actions: LocationStepActions) {
    val there = location.problem == null
    SettingsRowSurface(Modifier.testTag(SearchLocationsTestTags.row(location.path))) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .toggleable(location.chosen, there, Role.Checkbox) { actions.onToggle(location.path) }
                .padding(horizontal = 4.dp, vertical = 8.dp),
        ) {
            Checkbox(
                checked = location.chosen,
                onCheckedChange = null,
                enabled = there,
                // The row is the toggle; the box keeps the size it has as a control of its own.
                modifier = Modifier.minimumInteractiveComponentSize()
                    .testTag(SearchLocationsTestTags.check(location.path)),
            )
            Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(
                    location.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (there) 1f else DISABLED_ALPHA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    location.path,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                )
                location.problem?.let { LocationProblem(it) }
            }
            IconButton(
                onClick = { actions.onRemove(location.path) },
                modifier = Modifier.testTag(SearchLocationsTestTags.remove(location.path)),
            ) { Icon(Icons.Rounded.Close, stringResource(Res.string.dedup_locations_remove, location.name)) }
        }
    }
}

/** "Skip" when only what was picked is checked, otherwise "Find duplicates" (off with nothing to check). */
@Composable
private fun StartBar(button: StartButton, starting: Boolean, notSaved: Boolean, onStart: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            if (notSaved) {
                Text(
                    stringResource(Res.string.dedup_step_not_saved),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Button(
                onClick = onStart,
                enabled = button != StartButton.NOTHING && !starting,
                modifier = Modifier.fillMaxWidth().testTag(SearchLocationsTestTags.START),
            ) {
                val label = if (button == StartButton.SKIP) Res.string.dedup_step_skip else Res.string.dedup_step_find
                Text(stringResource(label))
            }
        }
    }
}

/** As Material shows a control that is off. */
private const val DISABLED_ALPHA = 0.38f
