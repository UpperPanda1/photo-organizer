package org.rafee_m.photo.feature.organizer

import java.io.File
import java.text.DateFormat
import java.util.Date

internal actual fun imageModel(path: String): Any = File(path)

internal actual fun formatDate(millis: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))
