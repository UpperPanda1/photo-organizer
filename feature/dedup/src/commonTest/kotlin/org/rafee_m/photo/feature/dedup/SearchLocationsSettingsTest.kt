package org.rafee_m.photo.feature.dedup

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import kotlin.test.Test
import kotlin.test.assertEquals

/** How the predefined search locations are kept in the shared settings file. */
class SearchLocationsSettingsTest {
    @Test
    fun nothingStoredMeansNoLocations() {
        assertEquals(emptyList(), emptyPreferences().toSearchLocations())
    }

    @Test
    fun theListKeepsItsOrderAndEveryPathWhole() {
        // A path may hold spaces, commas, other scripts, even a line break: only NUL can never be in one.
        val paths = listOf("/sd/DCIM/Camera", "/sd/WhatsApp, old", "/sd/Фото 2025", "/sd/odd\nname", "/sd/A")
        val preferences = mutablePreferencesOf().apply { putSearchLocations(paths) }
        assertEquals(paths, preferences.toSearchLocations())
    }

    @Test
    fun aPathIsStoredOnce() {
        val preferences = mutablePreferencesOf().apply { putSearchLocations(listOf("/sd/A", "/sd/B", "/sd/A")) }
        assertEquals(listOf("/sd/A", "/sd/B"), preferences.toSearchLocations())
    }

    @Test
    fun anEmptyListStoresNothing() {
        val preferences = mutablePreferencesOf().apply {
            putSearchLocations(listOf("/sd/A"))
            putSearchLocations(emptyList())
        }
        assertEquals(emptyPreferences(), preferences)
    }

    @Test
    fun resettingTheOptionsKeepsTheLocations() {
        // Reset is "every option on this page"; the locations have a page of their own, like universal folders.
        val preferences = mutablePreferencesOf().apply {
            putSearchLocations(listOf("/sd/A"))
            putDedupConfig(DedupConfig())
        }
        assertEquals(listOf("/sd/A"), preferences.toSearchLocations())
    }

    @Test
    fun aValueOfTheWrongTypeReadsAsNoLocations() {
        val preferences = mutablePreferencesOf(intPreferencesKey("dedup_search_locations") to 3)
        assertEquals(emptyList(), preferences.toSearchLocations())
    }
}
