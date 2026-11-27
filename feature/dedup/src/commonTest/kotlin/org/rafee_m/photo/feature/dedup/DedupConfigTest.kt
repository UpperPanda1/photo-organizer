package org.rafee_m.photo.feature.dedup

import org.rafee_m.photo.core.dedup.AnalysisOptions
import org.rafee_m.photo.core.dedup.GroupingOptions
import org.rafee_m.photo.core.dedup.KeeperPolicy
import org.rafee_m.photo.core.dedup.KeeperRule
import org.rafee_m.photo.core.dedup.MarkDefaults
import org.rafee_m.photo.core.dedup.ScreenshotRule
import org.rafee_m.photo.core.dedup.SimilarityLevel
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Each option, changed alone, changes exactly its own switch of the search, the grouping or the marks (several
 * options are booleans side by side: a swap between two of them would pass a test that changes them together).
 */
class DedupConfigTest {
    private val base = DedupConfig()
    private val level = SimilarityLevel.CLOSE

    private fun DedupConfig.grouping() = grouping(level, emptySet())

    @Test
    fun theDefaultsAreTheOwnersDecisions() {
        assertEquals(
            AnalysisOptions(similar = true, edited = true, scene = true, rotations = false, 60_000),
            base.analysis
        )
        assertEquals(
            GroupingOptions(level, screenshots = ScreenshotRule.STRICT, keeper = KeeperPolicy()),
            base.grouping()
        )
        assertEquals(MarkDefaults(markExactCopies = true, markSuggestions = false), base.markDefaults)
    }

    @Test
    fun eachSearchOptionReachesOnlyItsOwnSwitch() {
        val analysis = base.analysis
        assertEquals(analysis.copy(similar = false), base.copy(findSimilar = false).analysis)
        assertEquals(analysis.copy(edited = false), base.copy(findEdited = false).analysis)
        assertEquals(analysis.copy(scene = false), base.copy(findScene = false).analysis)
        assertEquals(analysis.copy(rotations = true), base.copy(rotations = true).analysis)
        assertEquals(analysis.copy(sceneSpanMillis = 300_000), base.copy(sceneSpanSeconds = 300).analysis)
    }

    @Test
    fun eachGroupingOptionReachesOnlyItsOwnSwitch() {
        val grouping = base.grouping()
        assertEquals(grouping.copy(similar = false), base.copy(findSimilar = false).grouping())
        assertEquals(grouping.copy(edited = false), base.copy(findEdited = false).grouping())
        assertEquals(grouping.copy(scene = false), base.copy(findScene = false).grouping())
        assertEquals(
            grouping.copy(screenshots = ScreenshotRule.SKIP),
            base.copy(screenshots = ScreenshotRule.SKIP).grouping()
        )
        assertEquals(
            grouping.copy(keeper = KeeperPolicy(preferCameraFolder = false)),
            base.copy(preferCameraFolder = false).grouping(),
        )
        assertEquals(
            grouping.copy(keeper = KeeperPolicy(first = KeeperRule.OLDER)),
            base.copy(firstRule = KeeperRule.OLDER).grouping(),
        )
    }

    @Test
    fun eachMarkOptionReachesOnlyItsOwnSwitch() {
        assertEquals(MarkDefaults(markExactCopies = false), base.copy(markExactCopies = false).markDefaults)
        assertEquals(MarkDefaults(markSuggestions = true), base.copy(markSuggestions = true).markDefaults)
    }
}
