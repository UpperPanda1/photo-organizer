package org.rafee_m.photo.feature.dedup.locations

/** Callbacks of [LocationStep]; locations are named by path. */
@Suppress("LongParameterList") // One callback per user action; grouping them is the point.
class LocationStepActions(
    val onBack: () -> Unit,
    /** Store the list as shown. */
    val onSave: () -> Unit,
    val onToggle: (String) -> Unit,
    val onRemove: (String) -> Unit,
    /** Tick (true) or untick every location. */
    val onTickAll: (Boolean) -> Unit,
    /** Open the folder picker. */
    val onAdd: () -> Unit,
    val onStart: () -> Unit,
)
