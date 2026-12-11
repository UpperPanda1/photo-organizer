package org.rafee_m.photo.feature.dedup.results

import org.rafee_m.photo.core.data.ScanProgress
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.dedup.SimilarityLevel

/** What the results screen shows. */
sealed interface ResultsState {
    data object Loading : ResultsState

    /** The session no longer exists. */
    data object Missing : ResultsState

    data class Scanning(val progress: ScanProgress) : ResultsState

    /** Cancelled by the user: what was read is saved, so continuing is quick. */
    data object Stopped : ResultsState

    /** The scan failed (no storage access, storage removed). */
    data object Failed : ResultsState

    data class Ready(val results: Results) : ResultsState
}

/** How a member of a set will be treated. */
enum class MarkState {
    KEEP,

    /** Will be deleted (marked by default or by the user). */
    DELETE,

    /** Only suggested: kept unless the user accepts. */
    SUGGESTED,
}

data class MemberUi(
    val file: MediaFile,
    val state: MarkState,
    /** The proposed keeper. */
    val isKeeper: Boolean,
    /** Byte-identical to the proposed keeper. */
    val identicalToKeeper: Boolean,
    val editedCopy: Boolean,
    /** Hash distance to the keeper (bits of 64), null for exact copies. */
    val distance: Int?,
    val sharpness: Double?,
    /** Whether the user may mark it for deletion now (the last kept member may not). */
    val canDelete: Boolean,
    /** Proposed only as a suggestion: dashed until chosen; what Mark all and Unmark all suggestions act on. */
    val suggested: Boolean,
)

/** One set as shown: its members in the chosen order, keeper first. */
data class SetUi(
    val key: String,
    val kind: SetKind,
    val members: List<MemberUi>,
    /** What Delete would free from this set now. */
    val markedBytes: Long,
    /** What it frees when everything but the keeper goes. */
    val possibleBytes: Long,
) {
    val keeper: MemberUi get() = members.first { it.isKeeper }
    val openSuggestions: Int get() = members.count { it.state == MarkState.SUGGESTED }

    /** Suggestions the user marked (one by one, or all at once). */
    val markedSuggestions: Int get() = members.count { it.suggested && it.state == MarkState.DELETE }
}

/** The grouped results with the user's choices applied. */
data class Results(
    val name: String,
    val checked: Int,
    val unreadable: Int,
    /** Sets of the kind filter (all kinds when null), in the chosen order. */
    val sets: List<SetUi>,
    /** Sets per kind, whatever the filter. */
    val counts: Map<SetKind, Int>,
    val filter: SetKind?,
    val level: SimilarityLevel,
    /** Whether similar photos are searched (the level control shows only then). */
    val similarOn: Boolean,
    /** Marked in every set, whatever the filter: what Delete removes. */
    val markedCount: Int,
    val markedBytes: Long,
    /** Open suggestions of the sets shown: what "Mark all suggestions" marks. */
    val openSuggestions: Int,
    /** Marked suggestions of the sets shown: what "Unmark all suggestions" puts back (offered when none is open). */
    val markedSuggestions: Int,
)
