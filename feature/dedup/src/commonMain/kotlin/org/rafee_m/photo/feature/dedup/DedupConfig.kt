package org.rafee_m.photo.feature.dedup

import org.rafee_m.photo.core.dedup.AnalysisOptions
import org.rafee_m.photo.core.dedup.DismissedPair
import org.rafee_m.photo.core.dedup.GroupingOptions
import org.rafee_m.photo.core.dedup.KeeperPolicy
import org.rafee_m.photo.core.dedup.KeeperRule
import org.rafee_m.photo.core.dedup.MarkDefaults
import org.rafee_m.photo.core.dedup.ScreenshotRule
import org.rafee_m.photo.core.dedup.SimilarityLevel

/** The order of sets in the results. */
enum class SetSort { SPACE, DATE, SIZE }

/** The order of photos inside a set. */
enum class PhotoSort { QUALITY, LARGEST, NEWEST, OLDEST }

/** The choices each adjustable option offers (Settings → Find Duplicates). */
object DedupLimits {
    val minSizes = listOf(0L, 100_000L, 500_000L, 1_000_000L)
    val sceneSpans = listOf(10, 30, 60, 120, 300)
}

/**
 * Every Find Duplicates option (Settings → Find Duplicates). The defaults are the owner's decisions of 2026-11-27:
 * hidden folders included, rotated and mirrored copies off, similar and same-scene photos only suggested.
 */
data class DedupConfig(
    /** Also folders galleries skip (`.nomedia`), such as WhatsApp's `Sent`. */
    val includeHidden: Boolean = true,
    /** Files smaller than this are not checked (0: every file). */
    val minSizeBytes: Long = 0,
    val findSimilar: Boolean = true,
    val findEdited: Boolean = true,
    val findScene: Boolean = true,
    val rotations: Boolean = false,
    val screenshots: ScreenshotRule = ScreenshotRule.STRICT,
    /** How alike similar photos must be when results open. */
    val level: SimilarityLevel = SimilarityLevel.CLOSE,
    /** Photos further apart in time are never one scene. */
    val sceneSpanSeconds: Int = 60,
    val preferCameraFolder: Boolean = true,
    val firstRule: KeeperRule = KeeperRule.MORE_PIXELS,
    val sortSets: SetSort = SetSort.SPACE,
    val sortInSet: PhotoSort = PhotoSort.QUALITY,
    val markExactCopies: Boolean = true,
    val markSuggestions: Boolean = false,
) {
    val analysis: AnalysisOptions
        get() = AnalysisOptions(findSimilar, findEdited, findScene, rotations, sceneSpanSeconds * MILLIS_PER_SECOND)

    val markDefaults: MarkDefaults get() = MarkDefaults(markExactCopies, markSuggestions)

    fun grouping(level: SimilarityLevel, dismissed: Set<DismissedPair>, excluded: Set<String> = emptySet()) =
        GroupingOptions(
            level = level,
            similar = findSimilar,
            edited = findEdited,
            scene = findScene,
            screenshots = screenshots,
            keeper = KeeperPolicy(preferCameraFolder, firstRule),
            dismissed = dismissed,
            excluded = excluded,
        )

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
