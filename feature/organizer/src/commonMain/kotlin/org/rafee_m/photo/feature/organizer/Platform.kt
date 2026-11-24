package org.rafee_m.photo.feature.organizer

import androidx.compose.runtime.Composable
import org.rafee_m.photo.core.session.SessionItem

/** What the image loader should load for a file path (on Android a `File`, so no path is URI-parsed). */
internal expect fun imageModel(path: String): Any

/**
 * What the image loader should load for a small preview of a file: on Android the system's cached thumbnail when
 * there is one (see `addMediaThumbnails`), otherwise the file decoded at the preview's size.
 */
internal expect fun thumbnailModel(path: String): Any

/**
 * Opens a photo or video in another app the user picks (a viewer, an editor). Remembered per screen; does nothing
 * visible but a short message when the file cannot be handed over.
 */
@Composable
expect fun rememberOpenElsewhere(): (SessionItem) -> Unit

/** A date (milliseconds since 1970) in the device's short date format, e.g. "Feb 20, 2025". */
internal expect fun formatDate(millis: Long): String
