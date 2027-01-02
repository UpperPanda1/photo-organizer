package org.rafee_m.photo.feature.batch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.designsystem.component.SettingsHeading
import org.rafee_m.photo.core.media.thumbnailModel
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.clean_photos
import org.rafee_m.photo.feature.batch.resources.photos_hint

// What the tools' pages have in common: the photos that a tap leaves out, the bar with the one button, and the page
// for a selection without any photo.

private const val LEFT_OUT_ALPHA = 0.38f
private val ThumbnailSize = 48.dp
private val ThumbnailShape = RoundedCornerShape(8.dp)

/** The title over the photos, what a tap does, and [leftAlone]: how many files the tool can do nothing with. */
@Composable
internal fun PhotosHeader(leftAlone: String?) {
    Column {
        SettingsHeading(stringResource(Res.string.clean_photos))
        Column(Modifier.padding(start = 32.dp, end = 32.dp, bottom = 8.dp)) {
            Small(stringResource(Res.string.photos_hint))
            if (leftAlone != null) Small(leftAlone, MaterialTheme.colorScheme.tertiary)
        }
    }
}

/**
 * One photo: its picture, its [title], with [showFolder] where it is, and [details] of what happens to it. A tap
 * leaves it out or takes it in again, unless the tool cannot do anything with it ([canChoose]).
 */
@Composable
@Suppress("LongParameterList") // one photo, its state, and what differs between the tools
internal fun PhotoRow(
    photo: RenameFile,
    title: String,
    showFolder: Boolean,
    canChoose: Boolean,
    isIn: Boolean,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    details: @Composable () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isIn, enabled = canChoose, role = Role.Checkbox) { onToggle(photo.path) }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
            .then(modifier),
    ) {
        AsyncImage(
            model = thumbnailModel(photo.path),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(ThumbnailSize)
                .alpha(if (isIn) 1f else LEFT_OUT_ALPHA)
                .clip(ThumbnailShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            photo.folderName?.takeIf { showFolder }?.let { Small(it) }
            details()
        }
        if (canChoose) Checkbox(checked = isIn, onCheckedChange = null)
    }
}

@Composable
internal fun Small(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color)
}

/** [text]: what is still missing or what will happen, above the one button that says exactly what it does. */
@Composable
@Suppress("LongParameterList") // two texts with their tags, the progress, the button
internal fun BottomAction(
    text: String,
    textTag: String,
    progress: Float?,
    button: String,
    buttonTag: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (progress != null) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(textTag),
            )
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().testTag(buttonTag),
            ) { Text(button, textAlign = TextAlign.Center) }
        }
    }
}

/** Whether the keyboard is open. */
@Composable
internal fun rememberIsTyping(): State<Boolean> {
    val keyboard = WindowInsets.ime
    val density = LocalDensity.current
    return remember(keyboard, density) { derivedStateOf { keyboard.getBottom(density) > 0 } }
}

/** What was picked holds no photo. */
@Composable
internal fun NothingFound(
    icon: ImageVector,
    title: StringResource,
    body: StringResource,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
