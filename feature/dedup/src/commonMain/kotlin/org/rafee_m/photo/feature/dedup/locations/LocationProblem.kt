package org.rafee_m.photo.feature.dedup.locations

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.data.FolderProblem
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_no_storage
import org.rafee_m.photo.feature.dedup.resources.dedup_locations_not_found

/** Why a location cannot be searched now, under its path. Shared by the settings page and the new scan's step. */
@Composable
internal fun LocationProblem(problem: FolderProblem) = Text(
    stringResource(
        when (problem) {
            FolderProblem.NOT_FOUND -> Res.string.dedup_locations_not_found
            FolderProblem.NO_STORAGE -> Res.string.dedup_locations_no_storage
        },
    ),
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.error,
)
