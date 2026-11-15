package org.rafee_m.photo.feature.organizer

/** What the image loader should load for a file path (on Android a `File`, so no path is URI-parsed). */
internal expect fun imageModel(path: String): Any

/**
 * What the image loader should load for a small preview of a file: on Android the system's cached thumbnail when
 * there is one (see `addMediaThumbnails`), otherwise the file decoded at the preview's size.
 */
internal expect fun thumbnailModel(path: String): Any

/** A date (milliseconds since 1970) in the device's short date format, e.g. "Feb 20, 2025". */
internal expect fun formatDate(millis: Long): String
