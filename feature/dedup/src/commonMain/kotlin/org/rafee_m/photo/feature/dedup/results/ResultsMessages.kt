package org.rafee_m.photo.feature.dedup.results

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.data.ScanStep
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_none_body
import org.rafee_m.photo.feature.dedup.resources.dedup_none_title
import org.rafee_m.photo.feature.dedup.resources.dedup_progress
import org.rafee_m.photo.feature.dedup.resources.dedup_progress_saved
import org.rafee_m.photo.feature.dedup.resources.dedup_rescan
import org.rafee_m.photo.feature.dedup.resources.dedup_reused
import org.rafee_m.photo.feature.dedup.resources.dedup_step_comparing
import org.rafee_m.photo.feature.dedup.resources.dedup_step_contents
import org.rafee_m.photo.feature.dedup.resources.dedup_step_fingerprints
import org.rafee_m.photo.feature.dedup.resources.dedup_step_listing
import org.rafee_m.photo.feature.dedup.resources.dedup_step_samples
import org.rafee_m.photo.feature.dedup.resources.dedup_step_scene
import org.rafee_m.photo.feature.dedup.resources.dedup_stop
import org.rafee_m.photo.feature.dedup.settings.label

// The results screen's full-screen states: scan progress, stopped, failed, nothing found.

@Composable
internal fun ScanProgressView(state: ResultsState.Scanning, onStop: () -> Unit) {
    val progress = state.progress
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp).testTag(DedupTestTags.SCAN_PROGRESS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(progress.step.label),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        if (progress.total > 0) {
            LinearProgressIndicator(
                progress = { progress.done.toFloat() / progress.total },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.dedup_progress, progress.done, progress.total),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        if (progress.reused > 0) {
            Text(
                stringResource(Res.string.dedup_reused, progress.reused),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = onStop, modifier = Modifier.testTag(DedupTestTags.STOP)) {
            Text(stringResource(Res.string.dedup_stop))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.dedup_progress_saved),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Suppress("LongParameterList") // an icon, two texts and one action
@Composable
internal fun Message(
    icon: ImageVector,
    title: StringResource,
    body: String,
    action: StringResource,
    tag: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAction, modifier = Modifier.testTag(tag)) { Text(stringResource(action)) }
    }
}

@Composable
internal fun NoDuplicates(results: Results, onRescan: () -> Unit) = Message(
    Icons.Rounded.TaskAlt,
    Res.string.dedup_none_title,
    pluralStringResource(Res.plurals.dedup_none_body, results.checked, results.checked),
    Res.string.dedup_rescan,
    DedupTestTags.NO_DUPLICATES,
    onRescan,
)

/** Nothing found at this level: said under the control that can loosen it. */
@Composable
internal fun NoneLine(results: Results) {
    Column(Modifier.padding(top = 16.dp).testTag(DedupTestTags.NO_DUPLICATES)) {
        Text(stringResource(Res.string.dedup_none_title), style = MaterialTheme.typography.titleSmall)
        Text(
            pluralStringResource(Res.plurals.dedup_none_body, results.checked, results.checked),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val ScanStep.label: StringResource
    get() = when (this) {
        ScanStep.LISTING -> Res.string.dedup_step_listing
        ScanStep.SAMPLES -> Res.string.dedup_step_samples
        ScanStep.CONTENTS -> Res.string.dedup_step_contents
        ScanStep.FINGERPRINTS -> Res.string.dedup_step_fingerprints
        ScanStep.COMPARING -> Res.string.dedup_step_comparing
        ScanStep.SAME_SCENE -> Res.string.dedup_step_scene
    }
