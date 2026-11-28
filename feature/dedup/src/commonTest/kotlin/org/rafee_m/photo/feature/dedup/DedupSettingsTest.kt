package org.rafee_m.photo.feature.dedup

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import org.rafee_m.photo.core.dedup.KeeperRule
import org.rafee_m.photo.core.dedup.ScreenshotRule
import org.rafee_m.photo.core.dedup.SimilarityLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** How the Find Duplicates options are read from and written to the shared settings file. */
class DedupSettingsTest {
    /** Every option changed from its default, each to one of its choices. */
    private val everythingChanged = DedupConfig(
        includeHidden = false,
        minSizeBytes = 500_000,
        findSimilar = false,
        findEdited = false,
        findScene = false,
        rotations = true,
        screenshots = ScreenshotRule.SKIP,
        level = SimilarityLevel.LOOSE,
        sceneSpanSeconds = 300,
        preferCameraFolder = false,
        firstRule = KeeperRule.SHARPER,
        sortSets = SetSort.DATE,
        sortInSet = PhotoSort.OLDEST,
        markExactCopies = false,
        markSuggestions = true,
    )

    @Test
    fun nothingStoredMeansTheOwnersDefaults() {
        val defaults = emptyPreferences().toDedupConfig()
        assertEquals(DedupConfig(), defaults)
        assertTrue(defaults.includeHidden, "hidden folders on")
        assertEquals(false, defaults.rotations, "rotations off")
        assertEquals(false, defaults.markSuggestions, "suggestions only")
    }

    @Test
    fun everyOptionSurvivesBeingStored() {
        // Guard for the test itself: an option added to DedupConfig must be changed here too.
        val fields = DedupConfig().toString().removePrefix("DedupConfig(").removeSuffix(")").split(", ")
        val changed = everythingChanged.toString().removePrefix("DedupConfig(").removeSuffix(")").split(", ")
        fields.zip(changed).forEach { (a, b) -> assertNotEquals(a, b, "change ${a.substringBefore('=')} in this test") }

        val preferences = mutablePreferencesOf().apply { putDedupConfig(everythingChanged) }
        assertEquals(everythingChanged, preferences.toDedupConfig())
    }

    @Test
    fun defaultsAreNotStoredSoALaterDefaultChangeReachesEveryone() {
        val preferences = mutablePreferencesOf().apply {
            putDedupConfig(everythingChanged)
            putDedupConfig(DedupConfig())
        }
        assertEquals(emptyPreferences(), preferences)
    }

    @Test
    fun aValueOutsideItsChoicesOrUnknownReadsAsTheDefault() {
        val preferences = mutablePreferencesOf(
            longPreferencesKey("dedup_min_size_bytes") to 123L,
            intPreferencesKey("dedup_scene_span_seconds") to 7,
            stringPreferencesKey("dedup_level") to "SOMETHING_NEW",
        )
        assertEquals(DedupConfig(), preferences.toDedupConfig())
    }

    @Test
    fun aValueOfTheWrongTypeGivesTheDefaultsInsteadOfACrash() {
        val preferences = mutablePreferencesOf(stringPreferencesKey("dedup_min_size_bytes") to "big")
        assertEquals(DedupConfig(), preferences.toDedupConfig())
    }

    @Test
    fun theOptionsReachTheSearch() {
        val analysis = everythingChanged.analysis
        assertEquals(false, analysis.similar)
        assertEquals(true, analysis.rotations)
        assertEquals(300_000L, analysis.sceneSpanMillis)
        val grouping = everythingChanged.grouping(SimilarityLevel.SIMILAR, emptySet())
        assertEquals(SimilarityLevel.SIMILAR, grouping.level)
        assertEquals(ScreenshotRule.SKIP, grouping.screenshots)
        assertEquals(KeeperRule.SHARPER, grouping.keeper.first)
        assertEquals(false, grouping.keeper.preferCameraFolder)
        assertEquals(true, everythingChanged.markDefaults.markSuggestions)
    }
}
