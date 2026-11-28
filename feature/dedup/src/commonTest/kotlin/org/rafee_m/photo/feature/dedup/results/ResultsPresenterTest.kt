package org.rafee_m.photo.feature.dedup.results

import org.rafee_m.photo.core.data.ScanResult
import org.rafee_m.photo.core.dedup.DedupAnalysis
import org.rafee_m.photo.core.dedup.DuplicateSet
import org.rafee_m.photo.core.dedup.FoundPairs
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.dedup.MemberRole
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.dedup.SetMember
import org.rafee_m.photo.core.dedup.SimilarityLevel
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.PhotoSort
import org.rafee_m.photo.feature.dedup.SetSort
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.measureTime

/** What the results screen shows is computed on the main thread after each tap: it must stay cheap. */
class ResultsPresenterTest {
    private fun library(sets: Int, perSet: Int): List<DuplicateSet> = List(sets) { s ->
        val kind = SetKind.entries[s % SetKind.entries.size]
        DuplicateSet(
            kind,
            List(perSet) { m ->
                val file = MediaFile(
                    "/sd/F$s/IMG_$m.jpg",
                    3_000_000L - m * 1_000,
                    1_700_000_000_000L + s,
                    null,
                    4000,
                    3000
                )
                val role = when {
                    m == 0 -> MemberRole.KEEPER
                    kind == SetKind.EXACT -> MemberRole.COPY
                    else -> MemberRole.OTHER
                }
                SetMember(file, role, distance = if (kind == SetKind.EXACT) null else m, sharpness = m.toDouble())
            },
        )
    }

    private val result = ScanResult(
        DedupAnalysis(emptyList(), emptyList(), emptyList(), FoundPairs(), false, emptyList()),
        0,
        0
    )

    private fun show(sets: List<DuplicateSet>, chosen: Map<String, Boolean>, config: DedupConfig, cache: SetUiCache) =
        present("Camera", result, sets, chosen, config, SimilarityLevel.CLOSE, filter = null, cache = cache)

    @Test
    fun setsBuiltBeforeAreReusedOnlyWhileTheirChoicesAndOptionsAreUnchanged() {
        val sets = library(sets = 30, perSet = 4)
        val cache = SetUiCache()
        var chosen = mapOf(sets[1].members[1].file.path to false)
        var config = DedupConfig()
        show(sets, chosen, config, cache)

        val changed = sets[2].members[2].file.path
        chosen = chosen + (changed to false)
        cache.forget(listOf(changed))
        assertEquals(show(sets, chosen, config, SetUiCache()), show(sets, chosen, config, cache))

        config = config.copy(sortInSet = PhotoSort.LARGEST, markSuggestions = true)
        assertEquals(show(sets, chosen, config, SetUiCache()), show(sets, chosen, config, cache))

        config = config.copy(sortSets = SetSort.SIZE)
        assertEquals(show(sets, chosen, config, SetUiCache()), show(sets, chosen, config, cache))

        val regrouped = library(sets = 30, perSet = 3) // new set objects under the same keys
        assertEquals(show(regrouped, chosen, config, SetUiCache()), show(regrouped, chosen, config, cache))
    }

    @Test
    fun aTapInTwentyThousandPhotosRebuildsOneSetNotAll() {
        val sets = library(sets = 5_000, perSet = 4)
        val chosen = sets.take(2_000).associate { it.members[1].file.path to false }
        val config = DedupConfig()
        val cache = SetUiCache()
        val tapped = sets[4_000].members[2].file.path
        fun full() = show(sets, chosen, config, SetUiCache())
        fun tap() = cache.forget(listOf(tapped)).let { show(sets, chosen + (tapped to false), config, cache) }
        val before = show(sets, chosen, config, cache).sets.associateBy { it.key }

        val shown = tap()

        // What makes a tap cheap, checked exactly (a time limit failed at random on busy CI machines, 2026-11-28):
        // every set the tap did not touch is the very object shown before; only the tapped one is built again.
        val rebuilt = shown.sets.filter { it !== before.getValue(it.key) }.map { it.key }
        assertEquals(listOf(sets[4_000].key), rebuilt)
        assertEquals(5_000, shown.sets.size)
        assertEquals(
            1_667 * 3 + 2_000 - 667 + 1,
            shown.markedCount
        ) // every exact copy, 1 chosen per other set, the tap
        // For information only (the build machine: about 17 ms for all sets, 3 ms after a tap).
        repeat(3) {
            full()
            tap()
        } // warm up the JIT, as a phone's compiled code is
        val fullTook = List(RUNS) { measureTime { full() } }.min()
        val tapTook = List(RUNS) { measureTime { tap() } }.min()
        println("present(20,000 photos): all sets built $fullTook, after a tap $tapTook")
    }

    private companion object {
        const val RUNS = 7
    }
}
