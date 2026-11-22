package org.rafee_m.photo.core.session

import kotlin.random.Random

enum class SortField { NAME, DATE_TAKEN, DATE_MODIFIED, SIZE, RANDOM }

/** How a session's items are ordered. [ascending] is ignored for [SortField.RANDOM]. */
data class SortOrder(val field: SortField = SortField.DATE_TAKEN, val ascending: Boolean = false)

/**
 * Returns the items in [order]. Ties are broken by id so the result never depends on the input order.
 * [seed] makes [SortField.RANDOM] repeatable: the same items and seed always give the same order.
 */
fun List<SessionItem>.sortedFor(order: SortOrder, seed: Long): List<SessionItem> {
    if (order.field == SortField.RANDOM) return sortedWith(byId).shuffled(Random(seed))
    return sortedWith(order.comparator())
}

/** The order as a comparator, ties broken by id. [SortField.RANDOM] has none (it is a shuffle): this gives id order. */
internal fun SortOrder.comparator(): Comparator<SessionItem> {
    val byField: Comparator<SessionItem> = when (field) {
        SortField.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        SortField.DATE_TAKEN -> compareBy { it.dateTaken }
        SortField.DATE_MODIFIED -> compareBy { it.dateModified }
        SortField.SIZE -> compareBy { it.sizeBytes }
        SortField.RANDOM -> byId
    }
    return (if (ascending) byField else byField.reversed()).then(byId)
}

private val byId = compareBy<SessionItem> { it.id }
