package org.rafee_m.photo.feature.organizer.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folder_step_collapse
import org.rafee_m.photo.feature.organizer.resources.folder_step_expand
import org.rafee_m.photo.feature.organizer.resources.folder_step_section

/** A section's title (a heading) with its count, an optional [action], and a chevron; a tap opens or closes it. */
@Composable
internal fun SectionHeader(
    title: StringResource,
    count: Int,
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    val name = stringResource(title)
    val toggleLabel = stringResource(if (open) Res.string.folder_step_collapse else Res.string.folder_step_expand, name)
    SectionBarLayout(
        modifier = modifier.fillMaxWidth()
            .clickable(onClickLabel = toggleLabel, onClick = onToggle)
            .padding(start = 32.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        title = {
            Text(
                stringResource(Res.string.folder_step_section, name, count),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        },
        actions = action,
        chevron = {
            Box(Modifier.padding(12.dp)) {
                Icon(
                    if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null, // the row's click label says it
                )
            }
        },
    )
}

/**
 * A section bar: [title] at the start and [chevron] at the end, with [actions] between them when all fit on one line;
 * otherwise the actions go on a line of their own under the title, at the end, so they keep their words (small phone,
 * large text).
 */
@Composable
private fun SectionBarLayout(
    title: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    chevron: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(title, actions, chevron), modifier = modifier) { (titles, actionList, chevrons), limits ->
        val width = limits.maxWidth
        val loose = limits.copy(minWidth = 0, minHeight = 0)
        val chevron = chevrons.single().measure(loose)
        val actionsWidth = actionList.sumOf { it.maxIntrinsicWidth(Constraints.Infinity) }
        val oneLine = titles.single().maxIntrinsicWidth(Constraints.Infinity) + actionsWidth + chevron.width <= width
        val titleRoom = width - chevron.width - if (oneLine) actionsWidth else 0
        val title = titles.single().measure(loose.copy(maxWidth = titleRoom.coerceAtLeast(0)))
        // Intrinsic widths only decide the line: the actions may use all the room there is, never a pixel too little.
        val actionsRoom = if (oneLine) width - chevron.width - title.width else width
        val placedActions = actionList.map { it.measure(loose.copy(maxWidth = actionsRoom.coerceAtLeast(0))) }
        val actionsHeight = placedActions.maxOfOrNull { it.height } ?: 0
        val line = maxOf(title.height, chevron.height, if (oneLine) actionsHeight else 0)
        layout(width, line + if (oneLine) 0 else actionsHeight) {
            title.place(0, (line - title.height) / 2)
            chevron.place(width - chevron.width, (line - chevron.height) / 2)
            placedActions.forEach {
                if (oneLine) {
                    it.place(width - chevron.width - it.width, (line - it.height) / 2)
                } else {
                    it.place(width - it.width, line)
                }
            }
        }
    }
}
