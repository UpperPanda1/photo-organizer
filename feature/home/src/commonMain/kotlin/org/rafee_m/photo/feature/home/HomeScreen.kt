package org.rafee_m.photo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.theme.mirroredShape
import org.rafee_m.photo.feature.home.resources.Res
import org.rafee_m.photo.feature.home.resources.home_batch_description
import org.rafee_m.photo.feature.home.resources.home_batch_title
import org.rafee_m.photo.feature.home.resources.home_deduplicator_description
import org.rafee_m.photo.feature.home.resources.home_deduplicator_title
import org.rafee_m.photo.feature.home.resources.home_organizer_description
import org.rafee_m.photo.feature.home.resources.home_organizer_title
import org.rafee_m.photo.feature.home.resources.home_settings
import org.rafee_m.photo.feature.home.resources.home_title

// Neighbouring cards mirror each other's corner shape so they read as a set but stay distinguishable.
private val BigCorner = 40.dp
private val SmallCorner = 12.dp
private val OrganizerCardShape = mirroredShape(large = BigCorner, small = SmallCorner)

// The second card turns the signature shape around; the third has the first one's again.
private val DeduplicatorCardShape = mirroredShape(large = SmallCorner, small = BigCorner)

/**
 * The app's start screen: one card per tool plus a settings shortcut.
 * Stateless — it only reports what the user tapped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenOrganizer: () -> Unit,
    onOpenDeduplicator: () -> Unit,
    onOpenBatchTools: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.home_title)) },
                actions = {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag(HomeTestTags.SETTINGS_BUTTON),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(Res.string.home_settings))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(PaddingValues(horizontal = 16.dp, vertical = 8.dp)),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ToolCard(
                title = stringResource(Res.string.home_organizer_title),
                description = stringResource(Res.string.home_organizer_description),
                icon = Icons.Rounded.Swipe,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = OrganizerCardShape,
                onClick = onOpenOrganizer,
                modifier = Modifier.testTag(HomeTestTags.ORGANIZER_CARD),
            )
            ToolCard(
                title = stringResource(Res.string.home_deduplicator_title),
                description = stringResource(Res.string.home_deduplicator_description),
                icon = Icons.Rounded.ContentCopy,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = DeduplicatorCardShape,
                onClick = onOpenDeduplicator,
                modifier = Modifier.testTag(HomeTestTags.DEDUPLICATOR_CARD),
            )
            ToolCard(
                title = stringResource(Res.string.home_batch_title),
                description = stringResource(Res.string.home_batch_description),
                icon = Icons.Rounded.PhotoLibrary,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = OrganizerCardShape,
                onClick = onOpenBatchTools,
                modifier = Modifier.testTag(HomeTestTags.BATCH_CARD),
            )
        }
    }
}
