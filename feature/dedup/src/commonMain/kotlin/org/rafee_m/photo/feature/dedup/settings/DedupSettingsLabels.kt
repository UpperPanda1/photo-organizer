package org.rafee_m.photo.feature.dedup.settings

import org.jetbrains.compose.resources.StringResource
import org.rafee_m.photo.core.dedup.KeeperRule
import org.rafee_m.photo.core.dedup.ScreenshotRule
import org.rafee_m.photo.core.dedup.SimilarityLevel
import org.rafee_m.photo.feature.dedup.PhotoSort
import org.rafee_m.photo.feature.dedup.SetSort
import org.rafee_m.photo.feature.dedup.resources.Res
import org.rafee_m.photo.feature.dedup.resources.dedup_level_close
import org.rafee_m.photo.feature.dedup.resources.dedup_level_identical
import org.rafee_m.photo.feature.dedup.resources.dedup_level_loose
import org.rafee_m.photo.feature.dedup.resources.dedup_level_similar
import org.rafee_m.photo.feature.dedup.resources.dedup_rule_larger
import org.rafee_m.photo.feature.dedup.resources.dedup_rule_older
import org.rafee_m.photo.feature.dedup.resources.dedup_rule_original
import org.rafee_m.photo.feature.dedup.resources.dedup_rule_pixels
import org.rafee_m.photo.feature.dedup.resources.dedup_rule_sharper
import org.rafee_m.photo.feature.dedup.resources.dedup_screenshots_normal
import org.rafee_m.photo.feature.dedup.resources.dedup_screenshots_skip
import org.rafee_m.photo.feature.dedup.resources.dedup_screenshots_strict
import org.rafee_m.photo.feature.dedup.resources.dedup_sort_date
import org.rafee_m.photo.feature.dedup.resources.dedup_sort_largest
import org.rafee_m.photo.feature.dedup.resources.dedup_sort_newest
import org.rafee_m.photo.feature.dedup.resources.dedup_sort_oldest
import org.rafee_m.photo.feature.dedup.resources.dedup_sort_quality
import org.rafee_m.photo.feature.dedup.resources.dedup_sort_size
import org.rafee_m.photo.feature.dedup.resources.dedup_sort_space

/** The words for each option's choices, shared by the settings page and the results screen. */
internal val SimilarityLevel.label: StringResource
    get() = when (this) {
        SimilarityLevel.IDENTICAL -> Res.string.dedup_level_identical
        SimilarityLevel.CLOSE -> Res.string.dedup_level_close
        SimilarityLevel.SIMILAR -> Res.string.dedup_level_similar
        SimilarityLevel.LOOSE -> Res.string.dedup_level_loose
    }

internal val ScreenshotRule.label: StringResource
    get() = when (this) {
        ScreenshotRule.STRICT -> Res.string.dedup_screenshots_strict
        ScreenshotRule.NORMAL -> Res.string.dedup_screenshots_normal
        ScreenshotRule.SKIP -> Res.string.dedup_screenshots_skip
    }

internal val KeeperRule.label: StringResource
    get() = when (this) {
        KeeperRule.MORE_PIXELS -> Res.string.dedup_rule_pixels
        KeeperRule.SHARPER -> Res.string.dedup_rule_sharper
        KeeperRule.CAMERA_ORIGINAL -> Res.string.dedup_rule_original
        KeeperRule.LARGER_FILE -> Res.string.dedup_rule_larger
        KeeperRule.OLDER -> Res.string.dedup_rule_older
    }

internal val SetSort.label: StringResource
    get() = when (this) {
        SetSort.SPACE -> Res.string.dedup_sort_space
        SetSort.DATE -> Res.string.dedup_sort_date
        SetSort.SIZE -> Res.string.dedup_sort_size
    }

internal val PhotoSort.label: StringResource
    get() = when (this) {
        PhotoSort.QUALITY -> Res.string.dedup_sort_quality
        PhotoSort.LARGEST -> Res.string.dedup_sort_largest
        PhotoSort.NEWEST -> Res.string.dedup_sort_newest
        PhotoSort.OLDEST -> Res.string.dedup_sort_oldest
    }
