package org.rafee_m.photo.core.batch

import kotlin.math.abs

/**
 * Files that are one photo and keep one name: a photo with its raw file or its live video, and what programs store
 * beside it. [members] are files of the batch, the one whose date and values count first.
 */
internal class PhotoGroup(val members: List<RenameFile>, val place: Folder) {
    val lead: RenameFile get() = members.first()

    /** Files next to the photo that no screen shows and that must follow it, by path. */
    val followers = mutableListOf<Follower>()

    /** A listed photo or video of the same name that the user did not select. */
    var partnerLeftBehind = false

    val currentKeys: Set<String> = members.mapTo(HashSet()) { nameKey(stemOf(it.name)) }

    val dateMillis: Long = members.firstNotNullOfOrNull { it.takenMillis } ?: lead.modifiedMillis
}

/** [name] follows [owner] (its name is the owner's plus something), or the whole group when null. */
internal class Follower(val name: String, val owner: RenameFile?)

/** One folder: the names in it that the batch does not touch. [isForCopies]: nothing in it belongs to the batch. */
internal class Folder(val path: String, val isForCopies: Boolean = false) {
    val otherNames = HashSet<String>()
    val otherStems = HashSet<String>()
}

private const val SAME_SHOT_MILLIS = 2_000L
private const val DAY_MILLIS = 24 * 60 * 60 * 1_000L

/** Pixel phones name a raw pair "….RAW-01.COVER.jpg" and "….RAW-02.ORIGINAL.dng". */
private val PixelRawMark = Regex("""\.raw-\d\d\.(cover|original)$""")

private fun pairKey(name: String): String = nameKey(stemOf(name)).replace(PixelRawMark, "")

internal class PhotoGroups(
    files: List<RenameFile>,
    namesInFolders: Map<String, Collection<String>>,
    copyTo: ((folder: String) -> String)?,
) {
    val groups: List<PhotoGroup>

    init {
        val names = HashMap<String, MutableList<String>>()
        namesInFolders.forEach { (path, inside) -> names.getOrPut(nameKey(path)) { mutableListOf() } += inside }
        val byFolder = files.distinctBy { nameKey(it.path) }.groupBy { nameKey(it.folder) }
        groups = if (copyTo == null) {
            byFolder.flatMap { (key, inFolder) ->
                val folder = Folder(inFolder.first().folder)
                groupsOf(inFolder, folder).also { placeOthers(it, names[key].orEmpty(), folder) }
            }
        } else {
            val targets = HashMap<String, Folder>()
            byFolder.values.flatMap { inFolder ->
                val path = copyTo(inFolder.first().folder)
                val target = targets.getOrPut(nameKey(path)) { targetFolder(path, names[nameKey(path)].orEmpty()) }
                groupsOf(inFolder, target)
            }
        }
    }

    private fun targetFolder(path: String, names: List<String>) = Folder(path, isForCopies = true).apply {
        otherStems += names.map { nameKey(stemOf(it)) }
    }

    private fun groupsOf(files: List<RenameFile>, folder: Folder): List<PhotoGroup> =
        files.groupBy { pairKey(it.name) }.values.flatMap { sameName ->
            if (sameName.size == 1) return@flatMap listOf(PhotoGroup(sameName, folder))
            val found = mutableListOf<MutableList<RenameFile>>()
            sameName.sortedWith(compareBy<RenameFile> { kindOf(extensionOf(it.name)) }.thenBy { it.name })
                .forEach { file ->
                    val home = found.find { belongs(file, it) }
                    if (home != null) home += file else found += mutableListOf(file)
                }
            found.map { PhotoGroup(it, folder) }
        }

    /**
     * Same name alone is not enough: "1.jpg" and "1.png" of a download folder are two pictures, and a camera's
     * IMG_1234.dng is not the IMG_1234.jpg another phone took last year.
     */
    private fun belongs(file: RenameFile, group: List<RenameFile>): Boolean {
        val lead = group.first()
        val extension = extensionOf(file.name)
        val apart = file.takenMillis?.let { taken -> lead.takenMillis?.let { abs(taken - it) } }
        return when {
            kindOf(extensionOf(lead.name)) != FileKind.STILL -> false
            group.any { extensionOf(it.name).equals(extension, ignoreCase = true) } -> false
            // A camera set to save two formats writes both at once.
            kindOf(extension) == FileKind.STILL -> apart != null && apart <= SAME_SHOT_MILLIS
            // Generous: a video's clock can be in another time zone, and splitting a real pair is the worse mistake.
            else -> apart == null || apart <= DAY_MILLIS
        }
    }

    /** Gives each other name in the folder its role: follows a group, is a partner left behind, or just occupies. */
    private fun placeOthers(groups: List<PhotoGroup>, names: List<String>, folder: Folder) {
        val owners = HashMap<String, Pair<PhotoGroup, RenameFile>>()
        val byStem = HashMap<String, PhotoGroup>()
        for (group in groups) {
            group.members.forEach {
                owners[nameKey(it.name)] = group to it
                byStem.getOrPut(nameKey(stemOf(it.name))) { group }
            }
        }
        for (name in names) {
            val key = nameKey(name)
            if (key in owners) continue
            val stem = stemOf(key)
            val extension = extensionOf(key)
            val owner = owners[stem]
            val sameStem = byStem[stem]
            when {
                owner != null && !isListed(extension) -> owner.first.followers += Follower(name, owner.second)
                sameStem != null && followsBaseName(extension) -> sameStem.followers += Follower(name, owner = null)
                else -> {
                    if (sameStem != null && isListed(extension)) sameStem.partnerLeftBehind = true
                    folder.otherNames += key
                    folder.otherStems += stem
                }
            }
        }
    }
}
