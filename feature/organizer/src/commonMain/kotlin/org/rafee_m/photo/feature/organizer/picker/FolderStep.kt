package org.rafee_m.photo.feature.organizer.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsRowSurface
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.folders.ColumnReorder
import org.rafee_m.photo.feature.organizer.folders.DragHandle
import org.rafee_m.photo.feature.organizer.folders.SettleReorder
import org.rafee_m.photo.feature.organizer.folders.rememberColumnReorder
import org.rafee_m.photo.feature.organizer.folders.reorderable
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folder_sort_manual
import org.rafee_m.photo.feature.organizer.resources.folder_sort_name_asc
import org.rafee_m.photo.feature.organizer.resources.folder_sort_name_desc
import org.rafee_m.photo.feature.organizer.resources.folder_sort_picked
import org.rafee_m.photo.feature.organizer.resources.folder_step_collapse
import org.rafee_m.photo.feature.organizer.resources.folder_step_expand
import org.rafee_m.photo.feature.organizer.resources.folder_step_remove
import org.rafee_m.photo.feature.organizer.resources.folder_step_save
import org.rafee_m.photo.feature.organizer.resources.folder_step_section
import org.rafee_m.photo.feature.organizer.resources.folder_step_selected
import org.rafee_m.photo.feature.organizer.resources.folder_step_selected_none
import org.rafee_m.photo.feature.organizer.resources.folder_step_sort
import org.rafee_m.photo.feature.organizer.resources.folder_step_star
import org.rafee_m.photo.feature.organizer.resources.folder_step_universal
import org.rafee_m.photo.feature.organizer.resources.folder_step_universal_hint
import org.rafee_m.photo.feature.organizer.resources.folder_step_universal_none
import org.rafee_m.photo.feature.organizer.resources.folder_step_unstar
import org.rafee_m.photo.feature.organizer.resources.picker_add_folder
import org.rafee_m.photo.feature.organizer.resources.picker_back
import org.rafee_m.photo.feature.organizer.resources.picker_folders_hint
import org.rafee_m.photo.feature.organizer.resources.picker_folders_title
import org.rafee_m.photo.feature.organizer.resources.picker_skip
import org.rafee_m.photo.feature.organizer.resources.picker_start

/**
 * The second step of starting a session: two collapsible lists. **Universal folders** (from Settings; unticked at
 * first; with nothing ticked anywhere, "Skip" includes them all): unstar, remove or drag one, then Save (top bar)
 * stores the change. **Selected**: folders picked for this session: tick, remove, star (universal), drag, sort.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FolderStep(state: NewSessionState, actions: NewSessionActions, modifier: Modifier = Modifier) {
    val step = state.folderStep
    val folderActions = actions.folders
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.picker_folders_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onUp) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.picker_back))
                    }
                },
                actions = {
                    if (step.universalChanged) {
                        TextButton(
                            onClick = folderActions.onSaveUniversal,
                            modifier = Modifier.testTag(OrganizerTestTags.FOLDER_STEP_SAVE),
                        ) { Text(stringResource(Res.string.folder_step_save)) }
                    }
                },
            )
        },
        bottomBar = { StartButton(step.nothingTicked, state.creating, actions.onStart) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            Text(
                stringResource(Res.string.picker_folders_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
            )
            UniversalSection(step, folderActions)
            SelectedSection(step, folderActions)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun UniversalSection(step: FolderStepState, actions: FolderStepActions) {
    var open by rememberSaveable { mutableStateOf(true) }
    SectionHeader(
        Res.string.folder_step_universal,
        count = step.universal.size,
        open = open,
        onToggle = { open = !open },
        modifier = Modifier.testTag(OrganizerTestTags.FOLDER_STEP_UNIVERSAL),
    )
    if (!open) return
    Text(
        stringResource(Res.string.folder_step_universal_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 32.dp, end = 16.dp, bottom = 8.dp),
    )
    if (step.universal.isEmpty()) {
        EmptyText(Res.string.folder_step_universal_none)
    } else {
        FolderGroup(step.universal, universal = true, actions, actions.onReorderUniversal)
    }
}

@Composable
private fun SelectedSection(step: FolderStepState, actions: FolderStepActions) {
    var open by rememberSaveable { mutableStateOf(true) }
    SectionHeader(
        Res.string.folder_step_selected,
        count = step.selected.size,
        open = open,
        onToggle = { open = !open },
        modifier = Modifier.testTag(OrganizerTestTags.FOLDER_STEP_SELECTED),
    ) {
        if (step.selected.size > 1) SortMenu(step.sort, actions.onSort)
    }
    if (!open) return
    if (step.selected.isEmpty()) {
        EmptyText(Res.string.folder_step_selected_none)
    } else {
        FolderGroup(step.selected, universal = false, actions, actions.onReorderSelected)
    }
    ListItem(
        headlineContent = { Text(stringResource(Res.string.picker_add_folder)) },
        leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.padding(horizontal = 16.dp)
            .clickable(onClick = actions.onAdd)
            .testTag(OrganizerTestTags.PICKER_ADD_FOLDER),
    )
}

/** A section's title (a heading) with its count, an optional [action], and a chevron; a tap opens or closes it. */
@Composable
private fun SectionHeader(
    title: StringResource,
    count: Int,
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    val name = stringResource(title)
    val toggleLabel = stringResource(if (open) Res.string.folder_step_collapse else Res.string.folder_step_expand, name)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
            .clickable(onClickLabel = toggleLabel, onClick = onToggle)
            .padding(start = 32.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
    ) {
        Text(
            stringResource(Res.string.folder_step_section, name, count),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            softWrap = false,
            modifier = Modifier.semantics { heading() },
        )
        // The action gets the room left by the title (at the end), and shortens its label when that is too little.
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { action() }
        Box(Modifier.padding(12.dp)) {
            Icon(
                if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null, // the row's click label says it
            )
        }
    }
}

@Composable
private fun EmptyText(text: StringResource) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(start = 32.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
    )
}

/** One section's folders as a settings-style group; rows reorder by their handles. */
@Composable
private fun FolderGroup(
    folders: List<StepFolder>,
    universal: Boolean,
    actions: FolderStepActions,
    onReorder: (List<String>) -> Unit,
) {
    val reorder = rememberColumnReorder<String>()
    val keys = folders.map { it.path }
    val shown = reorder.shown(keys)
    val byPath = folders.associateBy { it.path }
    SettingsGroup {
        shown.forEach { path ->
            // Keyed, so a moved folder keeps its row (and TalkBack focus) instead of its position.
            key(path) {
                byPath[path]?.let { FolderRow(it, universal, reorder, keys, actions, onReorder) }
            }
        }
    }
    SettleReorder(reorder, keys)
}

@Suppress("LongParameterList") // The row, its section and the section's reorder state.
@Composable
private fun FolderRow(
    folder: StepFolder,
    universal: Boolean,
    reorder: ColumnReorder<String>,
    keys: List<String>,
    actions: FolderStepActions,
    onReorder: (List<String>) -> Unit,
) {
    SettingsRowSurface(Modifier.reorderable(reorder, folder.path).testTag(FolderStepTestTags.stepFolder(folder.path))) {
        // One toggle for the whole row (TalkBack: one checkbox, not a row and a checkbox).
        BoxWithConstraints(
            Modifier.toggleable(folder.ticked, role = Role.Checkbox) { actions.onToggle(folder.path) },
        ) {
            // Controls beside the name when the name keeps a readable width; under it on narrow screens or large text.
            val stacked = maxWidth < ControlsWidth + MinNameWidth * LocalDensity.current.fontScale.coerceAtLeast(1f)
            val controls = @Composable {
                StarButton(folder, universal, actions)
                IconButton(
                    onClick = { actions.onRemove(folder.path) },
                    modifier = Modifier.testTag(FolderStepTestTags.stepRemove(folder.path)),
                ) { Icon(Icons.Rounded.Close, stringResource(Res.string.folder_step_remove, folder.name)) }
                DragHandle(
                    reorder = reorder,
                    key = folder.path,
                    keys = keys,
                    name = folder.name,
                    onReorder = onReorder,
                    modifier = Modifier.testTag(FolderStepTestTags.stepHandle(folder.path)),
                )
            }
            Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = folder.ticked,
                        onCheckedChange = null,
                        // The row is the toggle; the box keeps the size it has as a control of its own.
                        modifier = Modifier.minimumInteractiveComponentSize()
                            .testTag(FolderStepTestTags.stepCheck(folder.path)),
                    )
                    Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            folder.name,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            folder.path,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.MiddleEllipsis,
                        )
                    }
                    if (!stacked) controls()
                }
                if (stacked) {
                    Row(Modifier.align(Alignment.End)) { controls() }
                }
            }
        }
    }
}

/** The three 48 dp controls and the row's side padding. */
private val ControlsWidth = 152.dp

/** Checkbox plus the narrowest name worth showing beside the controls (scaled with the text). */
private val MinNameWidth = 168.dp

/** Filled star: universal (tap to stop); outlined: a folder of this session (tap to make it universal). */
@Composable
private fun StarButton(folder: StepFolder, universal: Boolean, actions: FolderStepActions) {
    IconButton(
        onClick = { if (universal) actions.onUnstar(folder.path) else actions.onStar(folder.path) },
        modifier = Modifier.testTag(FolderStepTestTags.stepStar(folder.path)),
    ) {
        if (universal) {
            Icon(
                Icons.Rounded.Star,
                stringResource(Res.string.folder_step_unstar, folder.name),
                tint = MaterialTheme.colorScheme.primary,
            )
        } else {
            Icon(Icons.Rounded.StarOutline, stringResource(Res.string.folder_step_star, folder.name))
        }
    }
}

/** The selected folders' order: picked, by name either way; "your order" once dragged. */
@Composable
private fun SortMenu(current: FolderSort, onSort: (FolderSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }, modifier = Modifier.testTag(OrganizerTestTags.FOLDER_STEP_SORT)) {
            Icon(Icons.AutoMirrored.Rounded.Sort, stringResource(Res.string.folder_step_sort))
            Text(
                stringResource(current.label),
                modifier = Modifier.padding(start = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf(FolderSort.PICKED, FolderSort.NAME_ASC, FolderSort.NAME_DESC).forEach { choice ->
                DropdownMenuItem(
                    text = { Text(stringResource(choice.label)) },
                    onClick = {
                        open = false
                        onSort(choice)
                    },
                    leadingIcon = if (choice == current) ({ Icon(Icons.Rounded.Check, null) }) else null,
                )
            }
        }
    }
}

private val FolderSort.label: StringResource
    get() = when (this) {
        FolderSort.PICKED -> Res.string.folder_sort_picked
        FolderSort.NAME_ASC -> Res.string.folder_sort_name_asc
        FolderSort.NAME_DESC -> Res.string.folder_sort_name_desc
        FolderSort.MANUAL -> Res.string.folder_sort_manual
    }

/** "Skip" with nothing ticked (every universal folder), otherwise "Start". */
@Composable
private fun StartButton(nothingTicked: Boolean, creating: Boolean, onStart: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Button(
            onClick = onStart,
            enabled = !creating,
            modifier = Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag(OrganizerTestTags.START_BUTTON),
        ) {
            Text(stringResource(if (nothingTicked) Res.string.picker_skip else Res.string.picker_start))
        }
    }
}
