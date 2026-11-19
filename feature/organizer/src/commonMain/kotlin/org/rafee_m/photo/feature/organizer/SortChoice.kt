package org.rafee_m.photo.feature.organizer

import org.jetbrains.compose.resources.StringResource
import org.rafee_m.photo.core.session.SortField
import org.rafee_m.photo.core.session.SortOrder
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.sort_largest
import org.rafee_m.photo.feature.organizer.resources.sort_modified_newest
import org.rafee_m.photo.feature.organizer.resources.sort_modified_oldest
import org.rafee_m.photo.feature.organizer.resources.sort_name_az
import org.rafee_m.photo.feature.organizer.resources.sort_name_za
import org.rafee_m.photo.feature.organizer.resources.sort_newest
import org.rafee_m.photo.feature.organizer.resources.sort_oldest
import org.rafee_m.photo.feature.organizer.resources.sort_random
import org.rafee_m.photo.feature.organizer.resources.sort_smallest

/** The sort orders offered to the user, in menu order, each with its label. */
enum class SortChoice(val order: SortOrder, val label: StringResource) {
    NEWEST(SortOrder(SortField.DATE_TAKEN, ascending = false), Res.string.sort_newest),
    OLDEST(SortOrder(SortField.DATE_TAKEN, ascending = true), Res.string.sort_oldest),
    NAME_AZ(SortOrder(SortField.NAME, ascending = true), Res.string.sort_name_az),
    NAME_ZA(SortOrder(SortField.NAME, ascending = false), Res.string.sort_name_za),
    LARGEST(SortOrder(SortField.SIZE, ascending = false), Res.string.sort_largest),
    SMALLEST(SortOrder(SortField.SIZE, ascending = true), Res.string.sort_smallest),
    MODIFIED_NEWEST(SortOrder(SortField.DATE_MODIFIED, ascending = false), Res.string.sort_modified_newest),
    MODIFIED_OLDEST(SortOrder(SortField.DATE_MODIFIED, ascending = true), Res.string.sort_modified_oldest),
    RANDOM(SortOrder(SortField.RANDOM), Res.string.sort_random),
    ;

    companion object {
        /** The choice for a stored order; random ignores the direction. */
        fun of(order: SortOrder): SortChoice =
            entries.firstOrNull { it.order == order } ?: entries.first { it.order.field == order.field }
    }
}
