package org.rafee_m.photo.core.data

import org.rafee_m.photo.core.batch.RenameStep

private const val MAX_PATHS = 400

/**
 * Everything saved about the files of [moves] (each from its old path to its new one) follows them: decisions and
 * marks, or they would be applied to another photo that gets the old name; scan results, or the photos would be read
 * again. Call inside a transaction.
 *
 * Paths can trade places, so all rows are read before any is written.
 */
internal suspend fun RenameDao.followRenames(dedup: DedupDao, moves: List<RenameStep>) {
    if (moves.isEmpty()) return
    val newPaths = moves.associate { it.from to it.to }
    val old = newPaths.keys.chunked(MAX_PATHS)
    // Rows waiting at a new path are about a file that is long gone.
    val touched = (newPaths.keys + newPaths.values).chunked(MAX_PATHS)

    updateItems(
        old.flatMap { itemsAt(it) }.map { item ->
            val path = newPaths.getValue(item.path)
            item.copy(path = path, name = path.substringAfterLast('/'))
        },
    )
    updateSessionSources(sessionSources().mapNotNull { it.renamed(newPaths) })
    updateDedupSources(dedupSources().mapNotNull { it.renamed(newPaths) })

    val marks = old.flatMap { marksAt(it) }.map { it.copy(path = newPaths.getValue(it.path)) }
    val hashes = old.flatMap { dedup.hashes(it) }.map { it.renamed(newPaths.getValue(it.path)) }
    val verdicts = old.flatMap { verdictsWith(it) }.distinct().map { it.renamed(newPaths) }
    touched.forEach {
        dedup.deleteMarksEverywhere(it)
        dedup.deleteHashes(it)
        dedup.deleteVerdicts(it)
    }
    dedup.putMarks(marks)
    dedup.putHashes(hashes)
    dedup.putVerdicts(verdicts)
}

/** Null when none of the sources is a renamed file. */
private fun SourcesRow.renamed(newPaths: Map<String, String>): SourcesRow? {
    val paths = sources.split(SOURCE_SEPARATOR)
    return if (paths.any { it in newPaths }) {
        copy(sources = paths.joinToString(SOURCE_SEPARATOR) { newPaths[it] ?: it })
    } else {
        null
    }
}

/** The pair in its stored order again (the smaller path first). */
private fun PairVerdictEntity.renamed(newPaths: Map<String, String>): PairVerdictEntity {
    val a = newPaths[pathA] ?: pathA
    val b = newPaths[pathB] ?: pathB
    return if (a <= b) {
        copy(pathA = a, pathB = b)
    } else {
        PairVerdictEntity(b, a, sizeB, modifiedB, sizeA, modifiedA, inliers)
    }
}
