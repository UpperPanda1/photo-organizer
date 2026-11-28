package org.rafee_m.photo.core.dedup

/** What happens to a member unless the user says otherwise. */
enum class Proposal { KEEP, DELETE, SUGGEST_DELETE }

/** How sets are marked before the user touches them (Settings → Results). */
data class MarkDefaults(val markExactCopies: Boolean = true, val markSuggestions: Boolean = false)

/**
 * A set's members with the user's explicit choices ([chosen]: path → keep) over the proposals. A member is deleted
 * only when chosen so, or proposed as DELETE (an exact copy of the keeper; or any suggestion when the user asked
 * suggestions to be marked). Whatever is chosen, one member always stays: if every member would go, the keeper
 * stays.
 */
class SetMarks(val set: DuplicateSet, chosen: Map<String, Boolean>, defaults: MarkDefaults) {
    val proposals: Map<String, Proposal> = set.members.associate { it.file.path to proposal(it, defaults) }

    /** Path → deleted, after the "one stays" guard. */
    val deleted: Map<String, Boolean> = run {
        val raw = set.members.associate { member ->
            val path = member.file.path
            path to (chosen[path]?.let { !it } ?: (proposals.getValue(path) == Proposal.DELETE))
        }
        if (raw.values.all { it }) raw + (set.keeper.file.path to false) else raw
    }

    fun isDeleted(path: String): Boolean = deleted[path] == true

    /** Not chosen yet and only suggested for deletion: shown dashed, not counted. */
    fun isOpenSuggestion(path: String, chosen: Map<String, Boolean>): Boolean =
        path !in chosen && proposals[path] == Proposal.SUGGEST_DELETE

    val deletedFiles: List<MediaFile> get() = set.members.filter { isDeleted(it.file.path) }.map { it.file }

    val keptFiles: List<MediaFile> get() = set.members.filterNot { isDeleted(it.file.path) }.map { it.file }

    val freedBytes: Long get() = deletedFiles.sumOf { it.sizeBytes }

    /** Whether [path] may be deleted now without leaving the set empty (the last kept member may not). */
    fun canDelete(path: String): Boolean = isDeleted(path) || keptFiles.size > 1

    private fun proposal(member: SetMember, defaults: MarkDefaults): Proposal = when (member.role) {
        MemberRole.KEEPER -> Proposal.KEEP
        MemberRole.COPY -> if (defaults.markExactCopies) Proposal.DELETE else Proposal.SUGGEST_DELETE
        MemberRole.OTHER -> if (defaults.markSuggestions) Proposal.DELETE else Proposal.SUGGEST_DELETE
    }
}
