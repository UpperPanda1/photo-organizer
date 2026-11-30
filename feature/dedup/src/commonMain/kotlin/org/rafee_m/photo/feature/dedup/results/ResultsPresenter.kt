package org.rafee_m.photo.feature.dedup.results

import org.rafee_m.photo.core.data.ScanResult
import org.rafee_m.photo.core.dedup.Candidate
import org.rafee_m.photo.core.dedup.DuplicateSet
import org.rafee_m.photo.core.dedup.KeeperRules
import org.rafee_m.photo.core.dedup.MarkDefaults
import org.rafee_m.photo.core.dedup.MemberRole
import org.rafee_m.photo.core.dedup.Proposal
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.dedup.SetMarks
import org.rafee_m.photo.core.dedup.SetMember
import org.rafee_m.photo.core.dedup.SimilarityLevel
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.PhotoSort
import org.rafee_m.photo.feature.dedup.SetSort

/**
 * The results as shown: each set with the user's choices over its proposals, members keeper first then in the
 * chosen order, sets of the filtered kind in the chosen order, the marked totals over every set (Delete acts on all)
 * and the open and marked suggestions of the sets shown ("Mark all" and "Unmark all suggestions" act on those).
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
    cache: SetUiCache = SetUiCache(),
): Results {
    val all = sets.map { set -> cache.get(set, chosen, config) }
    val shown = cache.ordered(sets, all, config.sortSets).filter { filter == null || it.kind == filter }
    return Results(
        name = name,
        checked = result.listed,
        unreadable = result.analysis.unreadable.size,
        sets = shown,
        counts = all.groupingBy { it.kind }.eachCount(),
        filter = filter,
        level = level,
        similarOn = config.findSimilar || config.findEdited,
        markedCount = all.sumOf { set -> set.members.count { it.state == MarkState.DELETE } },
        markedBytes = all.sumOf { it.markedBytes },
        openSuggestions = shown.sumOf { it.openSuggestions },
        markedSuggestions = shown.sumOf { it.markedSuggestions },
    )
}

/**
 * Sets as shown, reused while their set (the same grouping), the choices of its photos and the options they depend
 * on are unchanged: a tap rebuilds the one set it changed, not every set (`project.md` §5.6; 20,000 photos: about
 * 20 ms per tap on the build machine before). Not thread-safe: one owner at a time.
 */
internal class SetUiCache {
    private val built = HashMap<String, Pair<DuplicateSet, SetUi>>()

    /** Path → key of the set it was built in. */
    private val setOf = HashMap<String, String>()
    private var basis: Pair<MarkDefaults, PhotoSort>? = null

    fun get(set: DuplicateSet, chosen: Map<String, Boolean>, config: DedupConfig): SetUi {
        val wanted = config.markDefaults to config.sortInSet
        if (wanted != basis) {
            built.clear()
            basis = wanted
        }
        built[set.key]?.let { (cached, ui) -> if (cached === set) return ui }
        set.members.forEach { setOf[it.file.path] = set.key }
        return setUi(set, SetMarks(set, chosen, config.markDefaults), chosen, config.sortInSet)
            .also { built[set.key] = set to it }
    }

    private var orderedFor: List<DuplicateSet>? = null
    private var orderedBy: SetSort? = null
    private var order = IntArray(0)

    /**
     * [all] (built from [sets], in that order) in the chosen order. A set's place depends on the set alone (space it
     * can free, its keeper's date, its size), never on choices: the order is kept while the grouping and the sort are.
     */
    fun ordered(sets: List<DuplicateSet>, all: List<SetUi>, sort: SetSort): List<SetUi> {
        if (orderedFor !== sets || orderedBy != sort) {
            val comparator = setOrder(sort)
            order = all.indices.sortedWith { a, b -> comparator.compare(all[a], all[b]) }.toIntArray()
            orderedFor = sets
            orderedBy = sort
        }
        return order.map { all[it] }
    }

    /** The choices of [paths] changed: their sets are built again when next shown. */
    fun forget(paths: Collection<String>) {
        paths.forEach { path -> setOf[path]?.let(built::remove) }
    }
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
            suggested = marks.proposals[path] == Proposal.SUGGEST_DELETE,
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
