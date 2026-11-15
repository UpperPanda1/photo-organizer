package org.rafee_m.photo.feature.organizer

import kotlin.math.roundToLong

private const val KILO = 1000.0
private const val FIRST_UNIT_WITH_DECIMAL = 2 // MB
private const val TENTHS = 10
private val Units = listOf("B", "kB", "MB", "GB", "TB")

/** "2.0 MB": decimal units, as Android's own file manager shows them; one decimal from MB up. */
fun formatSize(bytes: Long): String {
    var value = bytes.toDouble()
    var unit = 0
    while (value >= KILO && unit < Units.lastIndex) {
        value /= KILO
        unit++
    }
    val number = if (unit < FIRST_UNIT_WITH_DECIMAL) value.roundToLong().toString() else oneDecimal(value)
    return "$number ${Units[unit]}"
}

private fun oneDecimal(value: Double): String {
    val tenths = (value * TENTHS).roundToLong()
    return "${tenths / TENTHS}.${tenths % TENTHS}"
}
