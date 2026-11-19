package org.rafee_m.photo.feature.organizer

import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale

internal actual fun imageModel(path: String): Any = File(path)

/** The formatter for the current locale; built again only when the locale changes. Used from the main thread. */
private var dateFormat: Pair<Locale, DateFormat>? = null

internal actual fun formatDate(millis: Long): String {
    val locale = Locale.getDefault()
    val format = dateFormat?.takeIf { it.first == locale }?.second
        ?: DateFormat.getDateInstance(DateFormat.MEDIUM, locale).also { dateFormat = locale to it }
    return format.format(Date(millis))
}
