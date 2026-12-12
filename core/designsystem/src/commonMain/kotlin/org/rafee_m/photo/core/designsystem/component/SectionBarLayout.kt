package org.rafee_m.photo.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints

/**
 * A list's bar: [title] at the start and the optional [trailing] (e.g. a chevron) at the end, with [actions] between
 * them when all fit on one line; otherwise the actions go on a line of their own under the title, at the end, so
 * neither the title nor the actions' words are cut (small phone, large text). Give it a bounded width.
 */
@Composable
fun SectionBarLayout(
    title: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Layout(contents = listOf(title, actions, trailing), modifier = modifier) { (titles, actionList, ends), limits ->
        val width = limits.maxWidth
        val loose = limits.copy(minWidth = 0, minHeight = 0)
        val end = ends.singleOrNull()?.measure(loose)
        val endWidth = end?.width ?: 0
        val actionsWidth = actionList.sumOf { it.maxIntrinsicWidth(Constraints.Infinity) }
        val oneLine = titles.single().maxIntrinsicWidth(Constraints.Infinity) + actionsWidth + endWidth <= width
        val titleRoom = width - endWidth - if (oneLine) actionsWidth else 0
        val title = titles.single().measure(loose.copy(maxWidth = titleRoom.coerceAtLeast(0)))
        // Intrinsic widths only decide the line: the actions may use all the room there is, never a pixel too little.
        val actionsRoom = if (oneLine) width - endWidth - title.width else width
        val placedActions = actionList.map { it.measure(loose.copy(maxWidth = actionsRoom.coerceAtLeast(0))) }
        val actionsHeight = placedActions.maxOfOrNull { it.height } ?: 0
        val line = maxOf(title.height, end?.height ?: 0, if (oneLine) actionsHeight else 0)
        layout(width, line + if (oneLine) 0 else actionsHeight) {
            title.place(0, (line - title.height) / 2)
            end?.place(width - endWidth, (line - end.height) / 2)
            placedActions.forEach {
                if (oneLine) {
                    it.place(width - endWidth - it.width, (line - it.height) / 2)
                } else {
                    it.place(width - it.width, line)
                }
            }
        }
    }
}
