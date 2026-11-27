package org.rafee_m.photo.feature.dedup.results

import org.rafee_m.photo.core.data.ScanResult
import org.rafee_m.photo.core.dedup.Candidate
import org.rafee_m.photo.core.dedup.DuplicateSet
import org.rafee_m.photo.core.dedup.KeeperRules
import org.rafee_m.photo.core.dedup.MemberRole
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.dedup.SetMarks
import org.rafee_m.photo.core.dedup.SetMember
import org.rafee_m.photo.core.dedup.SimilarityLevel
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.PhotoSort
import org.rafee_m.photo.feature.dedup.SetSort

/**
 * The results as shown: each set with the user's choices over its proposals, members keeper first then in the
 * chosen order, sets of the filtered kind in the chosen order, and totals over every set (Delete acts on all).
 * Pure: O(members) plus the sorts.
 */
@Suppress("LongParameterList") // everything the screen's state is made of
internal fun present(
    name: String,
    result: ScanResult,
    sets: List<DuplicateSet>,
    chosen: Map<String, Boolean>,
    config: DedupConfig,
    level: SimilarityLevel,
    filter: SetKind?,
): Results {
    val all = sets.map { set -> setUi(set, SetMarks(set, chosen, config.markDefaults), chosen, config.sortInSet) }
    val marked = all.flatMap { set -> set.members.filter { it.state == MarkState.DELETE } }
    return Results(
        name = name,
        checked = result.listed,
        unreadable = result.analysis.unreadable.size,
        sets = all.filter { filter == null || it.kind == filter }.sortedWith(setOrder(config.sortSets)),
        counts = all.groupingBy { it.kind }.eachCount(),
        filter = filter,
        level = level,
        similarOn = config.findSimilar || config.findEdited,
        markedCount = marked.size,
        markedBytes = marked.sumOf { it.file.sizeBytes },
        openSuggestions = all.sumOf { it.openSuggestions },
    )
}

private fun setUi(set: DuplicateSet, marks: SetMarks, chosen: Map<String, Boolean>, order: PhotoSort): SetUi {
    val keeper = set.keeper
    val others = set.members.drop(1).sortedWith(memberOrder(order))
    val members = (listOf(keeper) + others).map { member ->
        val path = member.file.path
        MemberUi(
            file = member.file,
            state = when {
                marks.isDeleted(path) -> MarkState.DELETE
                marks.isOpenSuggestion(path, chosen) -> MarkState.SUGGESTED
                else -> MarkState.KEEP
            },
            isKeeper = member === keeper,
            identicalToKeeper = member.role == MemberRole.COPY,
            editedCopy = member.editedCopy,
            distance = member.distance,
            sharpness = member.sharpness,
            canDelete = marks.canDelete(path),
        )
    }
    return SetUi(
        key = set.key,
        kind = set.kind,
        members = members,
        markedBytes = marks.freedBytes,
        possibleBytes = set.members.drop(1).sumOf { it.file.sizeBytes },
    )
}

private fun memberOrder(order: PhotoSort): Comparator<SetMember> = when (order) {
    PhotoSort.QUALITY -> Comparator { a, b ->
        KeeperRules.quality.compare(Candidate(a.file, a.sharpness), Candidate(b.file, b.sharpness))
    }
    PhotoSort.LARGEST -> compareByDescending<SetMember> { it.file.sizeBytes }.thenBy { it.file.path }
    PhotoSort.NEWEST -> compareByDescending<SetMember> { it.file.taken }.thenBy { it.file.path }
    PhotoSort.OLDEST -> compareBy<SetMember> { it.file.taken }.thenBy { it.file.path }
}

private fun setOrder(order: SetSort): Comparator<SetUi> = when (order) {
    SetSort.SPACE -> compareByDescending<SetUi> { it.possibleBytes }
    SetSort.DATE -> compareByDescending { it.keeper.file.taken }
    SetSort.SIZE -> compareByDescending { it.members.size }
}.thenBy { it.key }

/** When the photo was taken, or else changed. */
internal val org.rafee_m.photo.core.dedup.MediaFile.taken: Long get() = dateTaken ?: modifiedMillis
