package org.rafee_m.photo.feature.organizer

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import org.rafee_m.photo.core.session.UniversalPlacement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** How the swiper options are read from and written to the shared settings file. */
class SwiperSettingsTest {
    /** Every option changed from its default, each to a value inside its limits. */
    private val everythingChanged = SwiperConfig(
        swapDirections = true,
        showFileName = false,
        showDate = false,
        showSize = false,
        showOpenWithButton = false,
        showFullScreenButton = false,
        haptics = false,
        swipeThreshold = 0.4f,
        sameDistanceUpDown = true,
        flingVelocityDp = 1000f,
        preloadCount = 1,
        trayVisible = false,
        trayPosition = TrayPosition.BOTTOM,
        carryThreshold = 0.6f,
        trayStyle = TrayStyle.GRID,
        gridRows = 3,
        pageFlipDelayMillis = 900,
        stripVisible = false,
        stripThumbnailDp = 64,
        stripNumbers = false,
        universalPlacement = UniversalPlacement.START,
        defaultSort = SortChoice.LARGEST,
        pickerThumbnails = true,
    )

    @Test
    fun nothingStoredMeansTheDefaults() {
        assertEquals(SwiperConfig(), emptyPreferences().toSwiperConfig())
    }

    @Test
    fun everyOptionSurvivesBeingStored() {
        // Guard for the test itself: a field added to SwiperConfig must be changed here too.
        val defaults = SwiperConfig()
        val fields = defaults.toString().removePrefix("SwiperConfig(").removeSuffix(")").split(", ")
        val changed = everythingChanged.toString().removePrefix("SwiperConfig(").removeSuffix(")").split(", ")
        fields.zip(changed).forEach { (a, b) -> assertNotEquals(a, b, "change ${a.substringBefore('=')} in this test") }

        val preferences = mutablePreferencesOf().apply { putSwiperConfig(everythingChanged) }
        assertEquals(everythingChanged, preferences.toSwiperConfig())
    }

    @Test
    fun storedValuesOutsideTheLimitsAreBroughtInside() {
        val preferences = mutablePreferencesOf(
            floatPreferencesKey("swiper_swipe_threshold") to 5f,
            floatPreferencesKey("swiper_fling_velocity_dp") to -1f,
            floatPreferencesKey("swiper_carry_threshold") to Float.NaN,
            intPreferencesKey("swiper_preload_count") to 50,
            intPreferencesKey("swiper_grid_rows") to 0,
            longPreferencesKey("swiper_page_flip_delay_millis") to 1,
            intPreferencesKey("swiper_strip_thumbnail_dp") to 500,
        )
        val config = preferences.toSwiperConfig()
        assertEquals(SwiperLimits.swipeThreshold.endInclusive, config.swipeThreshold)
        assertEquals(SwiperLimits.flingVelocityDp.start, config.flingVelocityDp)
        assertEquals(SwiperConfig().carryThreshold, config.carryThreshold, "not a number: the default")
        assertEquals(SwiperLimits.preloadCount.last, config.preloadCount)
        assertEquals(SwiperLimits.gridRows.first, config.gridRows)
        assertEquals(SwiperLimits.pageFlipDelayMillis.first, config.pageFlipDelayMillis)
        assertEquals(SwiperLimits.stripThumbnailDp.last, config.stripThumbnailDp)
    }

    /** Owner, 2026-11-26: a short, easy flick counts (about SD Maid's feel); 1200 dp/s before. */
    @Test
    fun aFlickCountsFrom400DpPerSecondAndOlderStoredValuesStayInTheNewRange() {
        assertEquals(400f, SwiperConfig().flingVelocityDp)
        assertEquals(200f..1600f, SwiperLimits.flingVelocityDp)
        val stored = mutablePreferencesOf(floatPreferencesKey("swiper_fling_velocity_dp") to 2400f)
        assertEquals(1600f, stored.toSwiperConfig().flingVelocityDp)
    }

    @Test
    fun theDefaultsAreInsideTheLimitsAndPreloadingKeepsThePerformanceRule() {
        val defaults = SwiperConfig()
        assertTrue(defaults.swipeThreshold in SwiperLimits.swipeThreshold)
        assertTrue(defaults.flingVelocityDp in SwiperLimits.flingVelocityDp)
        assertTrue(defaults.carryThreshold in SwiperLimits.carryThreshold)
        assertTrue(defaults.preloadCount in SwiperLimits.preloadCount)
        assertTrue(defaults.gridRows in SwiperLimits.gridRows)
        assertTrue(defaults.pageFlipDelayMillis in SwiperLimits.pageFlipDelayMillis)
        assertTrue(defaults.stripThumbnailDp in SwiperLimits.stripThumbnailDp)
        assertTrue(SwiperLimits.preloadCount.last <= 3, "project.md §5.6 rule 5: preload only the next 2-3 cards")
    }

    @Test
    fun unknownStoredNamesFallBackToTheDefault() {
        val preferences = mutablePreferencesOf(
            stringPreferencesKey("swiper_tray_position") to "LEFT",
            stringPreferencesKey("swiper_tray_style") to "CAROUSEL",
            stringPreferencesKey("swiper_universal_placement") to "MIDDLE",
            stringPreferencesKey("swiper_default_sort") to "BY_COLOUR",
        )
        assertEquals(SwiperConfig(), preferences.toSwiperConfig())
    }

    @Test
    fun onlyOptionsThatDifferFromTheirDefaultAreStored() {
        // A default changed in a later version must still reach users who changed some other option.
        val preferences = mutablePreferencesOf().apply { putSwiperConfig(SwiperConfig(haptics = false)) }
        assertEquals(listOf("swiper_haptics"), preferences.asMap().keys.map { it.name })
        preferences.putSwiperConfig(SwiperConfig())
        assertTrue(preferences.asMap().isEmpty(), "setting an option back to its default removes it")
    }

    @Test
    fun theSingleDetailsSwitchOfAnEarlierVersionStillHidesEachDetail() {
        val preferences = mutablePreferencesOf(booleanPreferencesKey("swiper_show_details") to false)
        val config = preferences.toSwiperConfig()
        assertEquals(Triple(false, false, false), Triple(config.showFileName, config.showDate, config.showSize))

        // Written back: stored under the new keys, the old one gone.
        preferences.putSwiperConfig(config.copy(showSize = true))
        val stored = preferences.asMap().keys.map { it.name }.toSet()
        assertEquals(setOf("swiper_show_file_name", "swiper_show_date"), stored)
        assertEquals(config.copy(showSize = true), preferences.toSwiperConfig())
    }

    @Test
    fun aStoredValueOfTheWrongTypeGivesTheDefaultsInsteadOfACrash() {
        val preferences = mutablePreferencesOf(stringPreferencesKey("swiper_grid_rows") to "three")
        assertEquals(SwiperConfig(), preferences.toSwiperConfig())
    }

    @Test
    fun resettingRemovesOnlyTheSwiperOptions() {
        val theme = booleanPreferencesKey("theme_pure_black")
        val preferences = mutablePreferencesOf(theme to true).apply { putSwiperConfig(everythingChanged) }
        preferences.removeSwiperConfig()
        assertEquals(SwiperConfig(), preferences.toSwiperConfig())
        val left: Map<Preferences.Key<*>, Any> = mapOf(Pair(theme, true))
        assertEquals(left, preferences.asMap(), "the app's theme is left alone")
    }
}
