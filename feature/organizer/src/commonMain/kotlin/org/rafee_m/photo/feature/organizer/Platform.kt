package org.rafee_m.photo.feature.organizer

import androidx.compose.runtime.Composable
import org.rafee_m.photo.core.session.SessionItem

/**
 * Opens a photo or video in another app the user picks (a viewer, an editor). Remembered per screen; does nothing
 * visible but a short message when the file cannot be handed over.
 */
@Composable
expect fun rememberOpenElsewhere(): (SessionItem) -> Unit
