package org.rafee_m.photo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.feature.home.resources.Res
import org.rafee_m.photo.feature.home.resources.home_deduplicator_description
import org.rafee_m.photo.feature.home.resources.home_deduplicator_title
import org.rafee_m.photo.feature.home.resources.home_organizer_description
import org.rafee_m.photo.feature.home.resources.home_organizer_title
import org.rafee_m.photo.feature.home.resources.home_settings
import org.rafee_m.photo.feature.home.resources.home_title

// The two cards mirror each other's corner shape so they read as a pair but stay distinguishable.
private val BigCorner = 40.dp
private val SmallCorner = 12.dp
private val OrganizerCardShape = RoundedCornerShape(
    topStart = BigCorner,
    topEnd = SmallCorner,
    bottomEnd = BigCorner,
    bottomStart = SmallCorner,
)
private val DeduplicatorCardShape = RoundedCornerShape(
    topStart = SmallCorner,
    topEnd = BigCorner,
    bottomEnd = SmallCorner,
    bottomStart = BigCorner,
)

/**
 * The app's start screen: one card per tool plus a settings shortcut.
 * Stateless — it only reports what the user tapped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenOrganizer: () -> Unit,
    onOpenDeduplicator: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.home_title)) },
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
        }
    }
}
