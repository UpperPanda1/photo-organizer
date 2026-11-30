package org.rafee_m.photo.feature.dedup.results

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BurstMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.dedup.SimilarityLevel
import org.rafee_m.photo.core.media.formatSize
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_back
import org.rafee_m.photo.feature.dedup.resources.dedup_bar_summary
import org.rafee_m.photo.feature.dedup.resources.dedup_checked
import org.rafee_m.photo.feature.dedup.resources.dedup_collapse
import org.rafee_m.photo.feature.dedup.resources.dedup_continue
import org.rafee_m.photo.feature.dedup.resources.dedup_delete_marked
import org.rafee_m.photo.feature.dedup.resources.dedup_expand
import org.rafee_m.photo.feature.dedup.resources.dedup_failed_body
import org.rafee_m.photo.feature.dedup.resources.dedup_failed_title
import org.rafee_m.photo.feature.dedup.resources.dedup_filter_all
import org.rafee_m.photo.feature.dedup.resources.dedup_filter_exact
import org.rafee_m.photo.feature.dedup.resources.dedup_filter_scene
import org.rafee_m.photo.feature.dedup.resources.dedup_filter_similar
import org.rafee_m.photo.feature.dedup.resources.dedup_how_alike
import org.rafee_m.photo.feature.dedup.resources.dedup_kind_exact
import org.rafee_m.photo.feature.dedup.resources.dedup_kind_scene
import org.rafee_m.photo.feature.dedup.resources.dedup_kind_similar
import org.rafee_m.photo.feature.dedup.resources.dedup_mark_all
import org.rafee_m.photo.feature.dedup.resources.dedup_missing
import org.rafee_m.photo.feature.dedup.resources.dedup_rescan
import org.rafee_m.photo.feature.dedup.resources.dedup_retry
import org.rafee_m.photo.feature.dedup.resources.dedup_sets
import org.rafee_m.photo.feature.dedup.resources.dedup_sets_up_to
import org.rafee_m.photo.feature.dedup.resources.dedup_settings
import org.rafee_m.photo.feature.dedup.resources.dedup_stopped_body
import org.rafee_m.photo.feature.dedup.resources.dedup_stopped_title
import org.rafee_m.photo.feature.dedup.resources.dedup_suggestions_open
import org.rafee_m.photo.feature.dedup.resources.dedup_title
import org.rafee_m.photo.feature.dedup.resources.dedup_undo
import org.rafee_m.photo.feature.dedup.resources.dedup_unmark_all
import org.rafee_m.photo.feature.dedup.resources.dedup_unreadable
import org.rafee_m.photo.feature.dedup.resources.dedup_waiting
import org.rafee_m.photo.feature.dedup.settings.label

/** The order of the kinds, as the sections and chips show them. */
private val KindOrder = listOf(SetKind.EXACT, SetKind.SIMILAR, SetKind.SCENE)

/**
 * A session's scan and its results: progress while scanning (stop at any time; progress is saved), then the sets by
 * kind with what each frees, the "How alike" control for similar photos, and a bar counting what is marked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    name: String,
    state: ResultsState,
    actions: ResultsActions,
    modifier: Modifier = Modifier,
    delete: DeleteState = DeleteState.Idle,
    deleteActions: DeleteActions = DeleteActions(),
) {
    val results = (state as? ResultsState.Ready)?.results
    DeleteDialogs(delete, deleteActions)
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    // As the review and the approved mockup: the screen's name, then the session and what was checked.
                    Column {
                        Text(stringResource(Res.string.dedup_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val checked = results?.let {
                            pluralStringResource(Res.plurals.dedup_checked, it.checked, it.checked)
                        }
                        Text(
                            listOfNotNull(name.ifEmpty { null }, checked).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.dedup_back))
                    }
                },
                actions = {
                    if (state is ResultsState.Ready) {
                        IconButton(onClick = actions.onRescan, modifier = Modifier.testTag(DedupTestTags.RESCAN)) {
                            Icon(Icons.Rounded.Refresh, stringResource(Res.string.dedup_rescan))
                        }
                    }
                    IconButton(
                        onClick = actions.onOpenSettings,
                        modifier = Modifier.testTag(DedupTestTags.RESULTS_SETTINGS)
                    ) {
                        Icon(Icons.Rounded.Settings, stringResource(Res.string.dedup_settings))
                    }
                },
            )
        },
        bottomBar = {
            if (results != null && results.sets.isNotEmpty()) SummaryBar(results, actions, delete, deleteActions)
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                ResultsState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                ResultsState.Missing -> Text(stringResource(Res.string.dedup_missing), Modifier.align(Alignment.Center))
                is ResultsState.Scanning -> ScanProgressView(state, actions.onStop)
                ResultsState.Stopped -> Message(
                    Icons.Rounded.PauseCircle,
                    Res.string.dedup_stopped_title,
                    stringResource(Res.string.dedup_stopped_body),
                    Res.string.dedup_continue,
                    DedupTestTags.CONTINUE,
                    actions.onRescan,
                )
                ResultsState.Failed -> Message(
                    Icons.Rounded.ErrorOutline,
                    Res.string.dedup_failed_title,
                    stringResource(Res.string.dedup_failed_body),
                    Res.string.dedup_retry,
                    DedupTestTags.RETRY,
                    actions.onRescan,
                )
                is ResultsState.Ready -> ResultsList(state.results, actions)
            }
        }
    }
}

/**
 * The sets by kind. The similar section and its "How alike" control stay while similar photos are searched, also
 * with no set at the chosen level: otherwise a strict level would hide the very control that loosens it.
 */
@Composable
private fun ResultsList(results: Results, actions: ResultsActions) {
    var collapsed by rememberSaveable { mutableStateOf(setOf<String>()) }
    val nothing = results.counts.isEmpty()
    if (nothing && !results.similarOn) {
        NoDuplicates(results, actions.onRescan)
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().testTag(DedupTestTags.RESULTS_LIST),
    ) {
        if (!nothing) item(key = "filters") { Filters(results, actions.onFilter) }
        KindOrder.filter { results.filter == null || it == results.filter }.forEach { kind ->
            val sets = results.sets.filter { it.kind == kind }
            val levelShown = kind == SetKind.SIMILAR && results.similarOn
            if (sets.isNotEmpty() || levelShown) {
                section(kind, sets, results, open = kind.name !in collapsed, actions) {
                    collapsed = if (kind.name in collapsed) collapsed - kind.name else collapsed + kind.name
                }
            }
        }
        if (nothing) item(key = "none") { NoneLine(results) }
        if (results.unreadable > 0) {
            item(key = "unreadable") {
                Text(
                    pluralStringResource(Res.plurals.dedup_unreadable, results.unreadable, results.unreadable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Suppress("LongParameterList") // the section's data, state and callbacks
private fun LazyListScope.section(
    kind: SetKind,
    sets: List<SetUi>,
    results: Results,
    open: Boolean,
    actions: ResultsActions,
    onToggle: () -> Unit,
) {
    item(key = "header_${kind.name}") {
        SectionHeader(kind, sets, open, onToggle)
    }
    if (kind == SetKind.SIMILAR && results.similarOn && open) {
        item(key = "level") { LevelControl(results.level, actions.onLevel) }
    }
    if (open) {
        items(sets, key = { it.key }) { set -> SetCard(set, onOpen = { actions.onOpenSet(set.key) }) }
    }
}

@Composable
private fun Filters(results: Results, onFilter: (SetKind?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip(
            stringResource(Res.string.dedup_filter_all, results.counts.values.sum()),
            results.filter == null,
            DedupTestTags.FILTER_ALL
        ) {
            onFilter(null)
        }
        KindOrder.filter { (results.counts[it] ?: 0) > 0 }.forEach { kind ->
            Chip(
                stringResource(kind.filterLabel, results.counts[kind] ?: 0),
                results.filter == kind,
                DedupTestTags.filter(kind)
            ) {
                onFilter(kind)
            }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) {
            (
                {
                    Icon(
                        Icons.Rounded.Check,
                        null,
                        Modifier.size(FilterChipDefaults.IconSize)
                    )
                }
                )
        } else {
            null
        },
        modifier = Modifier.testTag(tag),
    )
}

/** Like the review screen's group headers: the kind's icon, its name and totals, open or closed. */
@Composable
private fun SectionHeader(kind: SetKind, sets: List<SetUi>, open: Boolean, onToggle: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(top = 16.dp, bottom = 6.dp)
            .testTag(DedupTestTags.section(kind)),
    ) {
        Surface(shape = CircleShape, color = kind.color, modifier = Modifier.size(28.dp)) {
            Icon(kind.icon, contentDescription = null, tint = kind.onColor, modifier = Modifier.padding(5.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(kind.title),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                stringResource(
                    Res.string.dedup_sets_up_to,
                    pluralStringResource(Res.plurals.dedup_sets, sets.size, sets.size),
                    formatSize(sets.sumOf { it.possibleBytes }),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            stringResource(if (open) Res.string.dedup_collapse else Res.string.dedup_expand),
        )
    }
}

/** How alike similar photos must be; changes regroup at once (no file is read). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LevelControl(level: SimilarityLevel, onLevel: (SimilarityLevel) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val title = stringResource(Res.string.dedup_how_alike)
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // As the shared SettingsSegmented: the row announced by its title, labels shrunk only as far as needed.
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().semantics { contentDescription = title }) {
            SimilarityLevel.entries.forEachIndexed { i, option ->
                SegmentedButton(
                    selected = option == level,
                    onClick = { onLevel(option) },
                    shape = SegmentedButtonDefaults.itemShape(i, SimilarityLevel.entries.size),
                    label = {
                        Text(
                            stringResource(option.label),
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = MinLabelSize,
                                maxFontSize = LocalTextStyle.current.fontSize,
                            ),
                        )
                    },
                    modifier = Modifier.testTag(DedupTestTags.level(option)),
                )
            }
        }
    }
}

/** What Delete would do now and the suggestions not accepted yet; after Delete is confirmed, the wait with Undo. */
@Composable
private fun SummaryBar(results: Results, actions: ResultsActions, delete: DeleteState, deleteActions: DeleteActions) {
    if (delete is DeleteState.Waiting) {
        WaitingBar(delete, deleteActions.onUndo)
        return
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
            Text(
                stringResource(
                    Res.string.dedup_bar_summary,
                    results.markedCount,
                    formatSize(results.markedBytes),
                    pluralStringResource(
                        Res.plurals.dedup_suggestions_open,
                        results.openSuggestions,
                        results.openSuggestions
                    ),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(DedupTestTags.BAR_SUMMARY),
            )
            Spacer(Modifier.size(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Every suggestion shown is marked: the same button puts them back.
                val unmark = results.openSuggestions == 0 && results.markedSuggestions > 0
                OutlinedButton(
                    onClick = if (unmark) actions.onUnmarkAllSuggestions else actions.onMarkAllSuggestions,
                    enabled = unmark || results.openSuggestions > 0,
                    modifier = Modifier.weight(1f).testTag(DedupTestTags.MARK_ALL),
                ) {
                    FittedLabel(stringResource(if (unmark) Res.string.dedup_unmark_all else Res.string.dedup_mark_all))
                }
                // The default filled button, as the review's Apply and the approved mockup (the question warns).
                Button(
                    onClick = deleteActions.onDelete,
                    enabled = results.markedCount > 0,
                    modifier = Modifier.weight(1f).testTag(DedupTestTags.DELETE_MARKED),
                ) { Text(stringResource(Res.string.dedup_delete_marked, results.markedCount), maxLines = 1) }
            }
        }
    }
}

/** Confirmed: counts down, and Undo cancels before anything is touched. */
@Composable
private fun WaitingBar(waiting: DeleteState.Waiting, onUndo: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
        ) {
            Text(
                pluralStringResource(Res.plurals.dedup_waiting, waiting.count, waiting.count, waiting.secondsLeft),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).testTag(DedupTestTags.WAITING),
            )
            Button(onClick = onUndo, modifier = Modifier.testTag(DedupTestTags.UNDO)) {
                Text(stringResource(Res.string.dedup_undo))
            }
        }
    }
}

internal val SetKind.title: StringResource
    get() = when (this) {
        SetKind.EXACT -> Res.string.dedup_kind_exact
        SetKind.SIMILAR -> Res.string.dedup_kind_similar
        SetKind.SCENE -> Res.string.dedup_kind_scene
    }

private val SetKind.filterLabel: StringResource
    get() = when (this) {
        SetKind.EXACT -> Res.string.dedup_filter_exact
        SetKind.SIMILAR -> Res.string.dedup_filter_similar
        SetKind.SCENE -> Res.string.dedup_filter_scene
    }

private val SetKind.icon: ImageVector
    get() = when (this) {
        SetKind.EXACT -> Icons.Rounded.ContentCopy
        SetKind.SIMILAR -> Icons.Rounded.Compare
        SetKind.SCENE -> Icons.Rounded.BurstMode
    }

/** The colour drawn on [color] (its "on" role, readable in light and dark). */
private val SetKind.onColor: Color
    @Composable get() = when (this) {
        SetKind.EXACT -> MaterialTheme.colorScheme.onTertiary
        SetKind.SIMILAR -> MaterialTheme.colorScheme.onSecondary
        SetKind.SCENE -> MaterialTheme.colorScheme.onPrimary
    }

/** Each kind its own colour role, as the review screen gives each decision its own. */
private val SetKind.color: Color
    @Composable get() = when (this) {
        SetKind.EXACT -> MaterialTheme.colorScheme.tertiary
        SetKind.SIMILAR -> MaterialTheme.colorScheme.secondary
        SetKind.SCENE -> MaterialTheme.colorScheme.primary
    }

/** As the shared segmented row's labels: the smallest size a label shrinks to on a narrow screen. */
private val MinLabelSize = 9.sp

/** A button's one-line label, shrunk as far as needed to show whole (narrow phone, large text), never grown. */
@Composable
internal fun FittedLabel(text: String) {
    Text(
        text,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = MinLabelSize, maxFontSize = LocalTextStyle.current.fontSize),
    )
}
