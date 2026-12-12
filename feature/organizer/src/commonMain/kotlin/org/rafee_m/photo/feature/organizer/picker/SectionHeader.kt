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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.SectionBarLayout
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
        trailing = {
            Box(Modifier.padding(12.dp)) {
                Icon(
                    if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null, // the row's click label says it
                )
            }
        },
    )
}
