package org.rafee_m.photo.feature.dedup.results

import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.dedup.SimilarityLevel

/** What the results screen reports. */
@Suppress("LongParameterList") // One callback per user action; grouping them is the point.
class ResultsActions(
    val onBack: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onRescan: () -> Unit,
    val onStop: () -> Unit,
    val onFilter: (SetKind?) -> Unit,
    val onLevel: (SimilarityLevel) -> Unit,
    val onMarkAllSuggestions: () -> Unit,
    /** Shown instead of Mark all once no suggestion is open and some are marked. */
    val onUnmarkAllSuggestions: () -> Unit,
    val onOpenSet: (String) -> Unit,
)
