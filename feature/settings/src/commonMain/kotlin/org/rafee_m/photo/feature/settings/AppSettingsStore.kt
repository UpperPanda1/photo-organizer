package org.rafee_m.photo.feature.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.rafee_m.photo.core.data.editIfPossible
import org.rafee_m.photo.core.data.recoverReadErrors

/** The app-wide settings, stored in the shared settings file. Reads and writes happen off the main thread. */
class AppSettingsStore(private val dataStore: DataStore<Preferences>) {
    /** The current settings, then every change. A file that cannot be read gives the defaults while it is retried. */
    val settings: Flow<AppSettings> = dataStore.data
        .recoverReadErrors()
        .map { it.toAppSettings() }
        .distinctUntilChanged()

    /** Changes the settings in one write. */
    suspend fun update(transform: (AppSettings) -> AppSettings) {
        dataStore.editIfPossible { preferences -> preferences.putAppSettings(transform(preferences.toAppSettings())) }
    }
}
