package org.rafee_m.photo.core.batch

/** Something the user should know about one photo before renaming. */
enum class RenameNote {
    /** No date taken: the date it was last changed is in the name. */
    MODIFIED_DATE_USED,

    /** No date taken: its number comes from the date it was last changed. */
    PLACED_BY_MODIFIED,

    /** No date taken, and such photos are left out: it keeps its name. */
    NO_DATE,

    /** Nothing would be left of its name: it keeps the old one. */
    EMPTY_NAME,

    /** Another photo has or gets this name, so a number was added. */
    SAME_NAME,

    /** Cut to the longest name Android takes. */
    SHORTENED,

    /** A value of the pattern (the camera, say) is not known for it. */
    VALUE_MISSING,

    /** Its raw file, or another half of a pair, is in the folder but not selected: it will keep the old name. */
    PARTNER_NOT_SELECTED,
}

/** What one photo of the batch will be called. [followers] (old name to new) are files renamed along with it. */
data class RenameItem(
    val file: RenameFile,
    val newName: String,
    val notes: Set<RenameNote>,
    val followers: List<Pair<String, String>> = emptyList(),
    /** The user left it out, or what belongs to it: it keeps its name and takes no number. */
    val leftOut: Boolean = false,
) {
    val changes: Boolean get() = newName != file.name || followers.any { (old, new) -> old != new }
}

/** The new names, in the order that numbers them. */
data class RenamePlan(val items: List<RenameItem>) {
    /** How many photos and videos get another name. */
    val renamed: Int get() = items.count { it.newName != it.file.name }
}

/**
 * The files of one batch. Made once per selection; [plan] is then cheap enough to call on every key typed.
 */
class RenameBatch private constructor(
    private val groups: List<PhotoGroup>,
    private val localTime: (Long) -> PhotoTime,
) {
    /**
     * [namesInFolders] is everything in the folders of [files] (path to names), also what is not a photo: without it a
     * clash with a file outside the batch goes unseen. [localTime] turns milliseconds into the phone's clock time.
     */
    constructor(
        files: List<RenameFile>,
        namesInFolders: Map<String, Collection<String>>,
        localTime: (Long) -> PhotoTime,
    ) : this(PhotoGroups(files, namesInFolders, copyTo = null).groups, localTime)

    private var ordered: Pair<RenameOrder, List<PhotoGroup>>? = null

    /**
     * New names for [rule]. Always free of clashes, also with files outside the batch and between names that differ in
     * letter case only: where two photos would get one name, a counted pattern takes the next free number and any
     * other adds "_2". Files with the same name but another type count as a clash too, or they would look like a pair.
     *
     * Photos at a path in [leftOut] stay as they are, with all that belongs to them; nobody else gets their name.
     */
    fun plan(rule: RenameRule, leftOut: Set<String> = emptySet()): RenamePlan {
        val usesDate = rule.pattern.usesDate
        val drafts = inOrder(rule.order).map { group ->
            if (group.members.any { it.path in leftOut }) leftOut(group) else draft(group, rule, usesDate)
        }
        NameGiver(rule, drafts).giveNames()
        return RenamePlan(drafts.flatMap { it.items(rule) })
    }

    /**
     * How to carry [plan] out: each step renames one path to a free one, so no file is ever replaced, whatever order
     * the names swap in. [wayBack] undoes them. [tag] makes the temporary names unique to this batch.
     */
    fun steps(plan: RenamePlan, tag: String): List<RenameStep> {
        val taken = HashSet<String>()
        plan.items.forEach { item -> taken += listOf(nameKey(item.file.name), nameKey(item.newName)) }
        groups.mapTo(HashSet()) { it.place }.forEach { taken += it.otherNames }
        return inSafeOrder(plan.moves()) { _, number, extension ->
            temporaryName(tag, number, extension) { nameKey(it) in taken }
        }
    }

    /** The paths of the photo at [path] and of what belongs to it (its raw file, its video), if they are listed. */
    fun togetherWith(path: String): Set<String> =
        groups.find { group -> group.members.any { it.path == path } }?.members.orEmpty().mapTo(HashSet()) { it.path }

    private fun leftOut(group: PhotoGroup) =
        Draft(group, NewName(listOf(""), emptyList(), missing = false)).apply {
            keepsName = true
            isLeftOut = true
        }

    private fun inOrder(order: RenameOrder): List<PhotoGroup> {
        ordered?.let { (known, groups) -> if (known == order) return groups }
        val byField: Comparator<PhotoGroup> = when (order.by) {
            OrderBy.DATE -> compareBy { it.dateMillis }
            OrderBy.NAME -> compareBy(NaturalOrder) { it.lead.name }
            OrderBy.MODIFIED -> compareBy { it.lead.modifiedMillis }
            OrderBy.SIZE -> compareBy { it.lead.sizeBytes }
        }
        val byFolder: Comparator<PhotoGroup> =
            if (order.byFolder) compareBy(NaturalOrder) { it.lead.folder } else Comparator { _, _ -> 0 }
        val sorted = groups.sortedWith(
            byFolder.then(if (order.ascending) byField else byField.reversed())
                .then(compareBy(NaturalOrder) { it.lead.name })
                .then(compareBy(NaturalOrder) { it.lead.path }),
        )
        ordered = order to sorted
        return sorted
    }

    private fun draft(group: PhotoGroup, rule: RenameRule, usesDate: Boolean): Draft {
        val dated = group.members.find { it.takenMillis != null }
        val time by lazy(LazyThreadSafetyMode.NONE) { dated?.takenTime ?: localTime(group.dateMillis) }
        val draft = Draft(group, newNameOf(rule, group, if (usesDate) time else null))
        draft.restartKey = when (rule.restart) {
            NumberRestart.NEVER -> null
            NumberRestart.FOLDER -> nameKey(group.lead.folder)
            NumberRestart.DAY -> Triple(time.year, time.month, time.day)
            NumberRestart.MONTH -> time.year to time.month
        }
        if (draft.newName.missing) draft.notes += RenameNote.VALUE_MISSING
        if (group.partnerLeftBehind) draft.notes += RenameNote.PARTNER_NOT_SELECTED
        if (usesDate && dated == null) {
            val leftOut = rule.noDate == NoDate.LEAVE_OUT
            draft.notes += if (leftOut) RenameNote.NO_DATE else RenameNote.MODIFIED_DATE_USED
            draft.keepsName = leftOut
        } else if (dated == null && rule.numbersByDate) {
            draft.notes += RenameNote.PLACED_BY_MODIFIED
        }
        return draft
    }

    companion object {
        /**
         * Names for copies of [files]: those of a folder go into the one [copyTo] says, and [namesInFolders] is about
         * these. The originals stay, so their names are taken like any other there, and nothing follows a copy. Only
         * for [plan].
         */
        fun forCopies(
            files: List<RenameFile>,
            namesInFolders: Map<String, Collection<String>>,
            localTime: (Long) -> PhotoTime,
            copyTo: (folder: String) -> String,
        ) = RenameBatch(PhotoGroups(files, namesInFolders, copyTo).groups, localTime)
    }
}

/** One group on its way to a name. */
internal class Draft(val group: PhotoGroup, val newName: NewName) {
    val notes = LinkedHashSet<RenameNote>()
    var restartKey: Any? = null
    var keepsName = false
    var isLeftOut = false
    var stem = ""

    /** Everything after the stem in the names of the group, the longest one: what the stem must leave room for. */
    private val endingBytes: Int = maxOf(
        group.members.maxOf { it.name.utf8Size() - stemOf(it.name).utf8Size() },
        group.followers.maxOfOrNull { it.name.utf8Size() - stemOf(it.owner?.name ?: it.name).utf8Size() } ?: 0,
    )

    val room: Int get() = MAX_NAME_BYTES - endingBytes

    fun items(rule: RenameRule): List<RenameItem> = group.members.map { file ->
        val followers = group.followers.filter { it.owner == file || (it.owner == null && file == group.lead) }
        if (keepsName && !group.place.isForCopies) {
            RenameItem(file, file.name, notes, leftOut = isLeftOut)
        } else {
            RenameItem(file, nameOf(file, rule), notes, followers.map { it.name to nameOf(it, rule) })
        }
    }

    /** Names the group would occupy with [stem], as keys. */
    fun keysWith(stem: String): List<String> {
        val key = nameKey(stem)
        return group.members.map { key + nameKey(endingOf(it.name)) } +
            group.followers.map { key + nameKey(it.name.substring(stemOf(it.owner?.name ?: it.name).length)) }
    }

    private fun nameOf(file: RenameFile, rule: RenameRule): String {
        val ending = endingOf(file.name)
        return stem + if (rule.lowercaseExtension) ending.lowercase() else ending
    }

    private fun nameOf(follower: Follower, rule: RenameRule): String =
        if (follower.owner == null) {
            stem + endingOf(follower.name)
        } else {
            nameOf(follower.owner, rule) + follower.name.substring(follower.owner.name.length)
        }
}
