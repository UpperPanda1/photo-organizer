package org.rafee_m.photo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.rafee_m.photo.core.designsystem.theme.mirroredShape

// Settings lists: a heading per category, then a group of rows. A group has the app's signature outer corners
// (large top-start and bottom-end, smaller on the other two) and small inner ones
// with a thin gap between rows (the grouped-list look of current Android settings); the rows sit on a raised surface
// so they stand out from the background in every theme, pure black included.

private val GroupCorner = 24.dp
private val GroupSmallCorner = 8.dp
private val RowCorner = 4.dp
private val RowGap = 2.dp
private val SidePadding = 16.dp
private val IconBadgeSize = 40.dp
private val IconSize = 22.dp
private const val BADGE_TINT_ALPHA = 0.12f
private const val DISABLED_ALPHA = 0.38f

/** A category heading: the primary colour and a title style set it apart from the rows below. */
@Composable
fun SettingsHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SidePadding + 16.dp, end = SidePadding, top = 28.dp, bottom = 10.dp)
            .semantics { heading() },
    )
}

/** One category's rows, framed as a group. Put `Settings…` rows inside. */
@Composable
fun SettingsGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .padding(horizontal = SidePadding)
            .clip(mirroredShape(large = GroupCorner, small = GroupSmallCorner)),
        verticalArrangement = Arrangement.spacedBy(RowGap),
        content = content,
    )
}

/** A row's raised surface inside a [SettingsGroup]. Use it directly for custom row content. */
@Composable
fun SettingsRowSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(RowCorner),
        modifier = modifier.fillMaxWidth(),
        content = content,
    )
}

/** Title, optional summary, an icon badge on the left, an optional control on the right, extra content below. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsRow(
    title: String,
    summary: String?,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
) {
    // A disabled row fades its text and icon; its control (switch, slider, buttons) shows its own disabled look.
    val faded = if (enabled) Modifier else Modifier.alpha(DISABLED_ALPHA)
    Column(modifier) {
        ListItem(
            headlineContent = { Text(title, modifier = faded) },
            supportingContent = summary?.let { { Text(it, modifier = faded) } },
            leadingContent = icon?.let { { IconBadge(it, faded) } },
            trailingContent = trailing,
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
        // Controls under the title use the row's full width, so they keep their size on narrow screens and with
        // large text.
        below?.let { Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) { it() } }
    }
}

/** The row's icon on a soft circle of the primary colour, like the home cards' badges. */
@Composable
private fun IconBadge(icon: ImageVector, modifier: Modifier) {
    val tint = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier.size(IconBadgeSize).background(tint.copy(alpha = BADGE_TINT_ALPHA), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(IconSize))
    }
}
