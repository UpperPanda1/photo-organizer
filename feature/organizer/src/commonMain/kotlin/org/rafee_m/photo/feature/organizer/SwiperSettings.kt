package org.rafee_m.photo.feature.organizer

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.rafee_m.photo.core.data.editIfPossible
import org.rafee_m.photo.core.data.putOrRemove
import org.rafee_m.photo.core.data.recoverReadErrors

/** The range each adjustable swiper option may take; the settings screen's sliders use the same limits. */
object SwiperLimits {
    val swipeThreshold = 0.15f..0.5f
    val flingVelocityDp = 200f..1600f
    val carryThreshold = 0.25f..0.7f

    /** At most 3, as `project.md` §5.6 rule 5 requires (preload only the next 2-3 cards). */
    val preloadCount = 1..3
    val gridRows = 1..3
    val pageFlipDelayMillis = 300L..1500L
    val stripThumbnailDp = 40..72
}

/** The swiper options in the app's shared settings file. Reads and writes happen off the main thread. */
class SwiperSettingsStore(private val dataStore: DataStore<Preferences>) {
    /** The current options, then every change. A file that cannot be read gives the defaults while it is retried. */
    val config: Flow<SwiperConfig> = dataStore.data
        .recoverReadErrors()
        .map { it.toSwiperConfig() }
        .distinctUntilChanged()

    /** Changes the options in one write. */
    suspend fun update(transform: (SwiperConfig) -> SwiperConfig) {
        dataStore.editIfPossible { preferences -> preferences.putSwiperConfig(transform(preferences.toSwiperConfig())) }
    }

    /** Back to the defaults (the app's other settings stay). */
    suspend fun reset() {
        dataStore.editIfPossible { it.removeSwiperConfig() }
    }
}

private val SwapDirections = booleanPreferencesKey("swiper_swap_directions")

/** One switch for name, size and date in versions before 2026-11-24; read as the default of the three below. */
private val LegacyShowDetails = booleanPreferencesKey("swiper_show_details")

private val ShowFileName = booleanPreferencesKey("swiper_show_file_name")
private val ShowDate = booleanPreferencesKey("swiper_show_date")
private val ShowSize = booleanPreferencesKey("swiper_show_size")
private val ShowOpenWithButton = booleanPreferencesKey("swiper_show_open_with_button")
private val ShowFullScreenButton = booleanPreferencesKey("swiper_show_full_screen_button")
private val Haptics = booleanPreferencesKey("swiper_haptics")
private val SwipeThreshold = floatPreferencesKey("swiper_swipe_threshold")
private val FlingVelocityDp = floatPreferencesKey("swiper_fling_velocity_dp")
private val SameDistanceUpDown = booleanPreferencesKey("swiper_same_distance_up_down")
private val PreloadCount = intPreferencesKey("swiper_preload_count")
private val TrayVisible = booleanPreferencesKey("swiper_tray_visible")
private val TrayPositionKey = stringPreferencesKey("swiper_tray_position")
private val CarryThreshold = floatPreferencesKey("swiper_carry_threshold")
private val TrayStyleKey = stringPreferencesKey("swiper_tray_style")
private val GridRows = intPreferencesKey("swiper_grid_rows")
private val PageFlipDelayMillis = longPreferencesKey("swiper_page_flip_delay_millis")
private val StripVisible = booleanPreferencesKey("swiper_strip_visible")
private val StripThumbnailDp = intPreferencesKey("swiper_strip_thumbnail_dp")
private val StripNumbers = booleanPreferencesKey("swiper_strip_numbers")
private val PickerThumbnails = booleanPreferencesKey("swiper_picker_thumbnails")
private val UniversalPlacementKey = stringPreferencesKey("swiper_universal_placement")
private val DefaultSort = stringPreferencesKey("swiper_default_sort")

/**
 * Reads the swiper options; anything missing or unknown is the default, anything out of range the nearest limit. A
 * value of the wrong type (a hand-edited file) gives all defaults rather than a crash.
 */
internal fun Preferences.toSwiperConfig(): SwiperConfig = try {
    readSwiperConfig()
} catch (_: ClassCastException) {
    SwiperConfig()
}

private fun Preferences.readSwiperConfig(): SwiperConfig {
    val d = SwiperConfig()
    // Someone who turned the old details switch off keeps all three details off until changed.
    val details = this[LegacyShowDetails]
    return SwiperConfig(
        swapDirections = valueOr(SwapDirections, d.swapDirections),
        showFileName = valueOr(ShowFileName, details ?: d.showFileName),
        showDate = valueOr(ShowDate, details ?: d.showDate),
        showSize = valueOr(ShowSize, details ?: d.showSize),
        showOpenWithButton = valueOr(ShowOpenWithButton, d.showOpenWithButton),
        showFullScreenButton = valueOr(ShowFullScreenButton, d.showFullScreenButton),
        haptics = valueOr(Haptics, d.haptics),
        swipeThreshold = this[SwipeThreshold].within(SwiperLimits.swipeThreshold, d.swipeThreshold),
        flingVelocityDp = this[FlingVelocityDp].within(SwiperLimits.flingVelocityDp, d.flingVelocityDp),
        sameDistanceUpDown = valueOr(SameDistanceUpDown, d.sameDistanceUpDown),
        preloadCount = valueOr(PreloadCount, d.preloadCount).coerceIn(SwiperLimits.preloadCount),
        trayVisible = valueOr(TrayVisible, d.trayVisible),
        trayPosition = enumOr(TrayPositionKey, d.trayPosition),
        carryThreshold = this[CarryThreshold].within(SwiperLimits.carryThreshold, d.carryThreshold),
        trayStyle = enumOr(TrayStyleKey, d.trayStyle),
        gridRows = valueOr(GridRows, d.gridRows).coerceIn(SwiperLimits.gridRows),
        pageFlipDelayMillis = valueOr(PageFlipDelayMillis, d.pageFlipDelayMillis)
            .coerceIn(SwiperLimits.pageFlipDelayMillis),
        stripVisible = valueOr(StripVisible, d.stripVisible),
        stripThumbnailDp = valueOr(StripThumbnailDp, d.stripThumbnailDp).coerceIn(SwiperLimits.stripThumbnailDp),
        stripNumbers = valueOr(StripNumbers, d.stripNumbers),
        universalPlacement = enumOr(UniversalPlacementKey, d.universalPlacement),
        defaultSort = enumOr(DefaultSort, d.defaultSort),
        pickerThumbnails = valueOr(PickerThumbnails, d.pickerThumbnails),
    )
}

/**
 * Writes the swiper options. Only values that differ from their default are kept, so a default changed in a later
 * version still reaches users who changed some other option. The app's other settings are left alone.
 */
internal fun MutablePreferences.putSwiperConfig(config: SwiperConfig) {
    val d = SwiperConfig()
    putOrRemove(SwapDirections, config.swapDirections, d.swapDirections)
    remove(LegacyShowDetails) // its value lives on in the three below
    putOrRemove(ShowFileName, config.showFileName, d.showFileName)
    putOrRemove(ShowDate, config.showDate, d.showDate)
    putOrRemove(ShowSize, config.showSize, d.showSize)
    putOrRemove(ShowOpenWithButton, config.showOpenWithButton, d.showOpenWithButton)
    putOrRemove(ShowFullScreenButton, config.showFullScreenButton, d.showFullScreenButton)
    putOrRemove(Haptics, config.haptics, d.haptics)
    putOrRemove(SwipeThreshold, config.swipeThreshold, d.swipeThreshold)
    putOrRemove(FlingVelocityDp, config.flingVelocityDp, d.flingVelocityDp)
    putOrRemove(SameDistanceUpDown, config.sameDistanceUpDown, d.sameDistanceUpDown)
    putOrRemove(PreloadCount, config.preloadCount, d.preloadCount)
    putOrRemove(TrayVisible, config.trayVisible, d.trayVisible)
    putOrRemove(TrayPositionKey, config.trayPosition.name, d.trayPosition.name)
    putOrRemove(CarryThreshold, config.carryThreshold, d.carryThreshold)
    putOrRemove(TrayStyleKey, config.trayStyle.name, d.trayStyle.name)
    putOrRemove(GridRows, config.gridRows, d.gridRows)
    putOrRemove(PageFlipDelayMillis, config.pageFlipDelayMillis, d.pageFlipDelayMillis)
    putOrRemove(StripVisible, config.stripVisible, d.stripVisible)
    putOrRemove(StripThumbnailDp, config.stripThumbnailDp, d.stripThumbnailDp)
    putOrRemove(StripNumbers, config.stripNumbers, d.stripNumbers)
    putOrRemove(UniversalPlacementKey, config.universalPlacement.name, d.universalPlacement.name)
    putOrRemove(DefaultSort, config.defaultSort.name, d.defaultSort.name)
    putOrRemove(PickerThumbnails, config.pickerThumbnails, d.pickerThumbnails)
}

/** Removes every swiper option, so all of them read as their defaults again (a default is never stored). */
internal fun MutablePreferences.removeSwiperConfig() = putSwiperConfig(SwiperConfig())

private fun Float?.within(limits: ClosedFloatingPointRange<Float>, default: Float): Float =
    if (this == null || isNaN()) default else coerceIn(limits)

private fun <T> Preferences.valueOr(key: Preferences.Key<T>, default: T): T = this[key] ?: default

/** The enum value stored by name under [key], or [default] when missing or no longer known. */
private inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, default: E): E =
    enumValues<E>().firstOrNull { it.name == this[key] } ?: default
