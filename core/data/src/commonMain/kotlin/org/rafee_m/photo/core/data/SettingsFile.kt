package org.rafee_m.photo.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen
import okio.Path

/** Name of the one preferences file every settings store of the app shares. */
const val SETTINGS_FILE_NAME = "settings.preferences_pb"

/** First wait before reading a settings file again after an error; doubled each time up to the maximum. */
internal const val SETTINGS_RETRY_MILLIS = 1_000L
internal const val SETTINGS_RETRY_MAX_MILLIS = 60_000L

/**
 * Opens the app's settings file. Call once per process (DataStore allows one open instance per file) and share the
 * result with every settings store. A damaged file is replaced by an empty one, so the app starts with the defaults
 * instead of failing.
 */
fun openSettingsDataStore(
    file: Path,
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
): DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath(
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    scope = scope,
    produceFile = { file },
)

/**
 * Settings never stop the app: if the file cannot be read, this gives empty preferences (= the defaults) at once and
 * tries again, waiting 1 s, 2 s, 4 s ... up to a minute between tries, so changes still arrive once it can be read.
 * The waits are suspended timers, not work. Cancellation is passed on.
 */
fun Flow<Preferences>.recoverReadErrors(): Flow<Preferences> = retryWhen { cause, attempt ->
    if (cause is CancellationException || cause !is Exception) return@retryWhen false
    if (attempt == 0L) emit(emptyPreferences())
    delay(retryDelayMillis(attempt))
    true
}

/** Changes the settings in one write. On a full phone they stay as they are: a switch springs back, the app goes on. */
suspend fun DataStore<Preferences>.editIfPossible(change: (MutablePreferences) -> Unit) {
    try {
        edit(change)
    } catch (_: IOException) {
        // Nothing was changed.
    }
}

/** Stores [value] under [key], or removes the key when [value] is the default, so only real choices are kept. */
fun <T> MutablePreferences.putOrRemove(key: Preferences.Key<T>, value: T, default: T) {
    if (value == default) remove(key) else this[key] = value
}

private fun retryDelayMillis(attempt: Long): Long =
    (SETTINGS_RETRY_MILLIS shl attempt.coerceAtMost(MAX_DOUBLINGS).toInt()).coerceAtMost(SETTINGS_RETRY_MAX_MILLIS)

/** Enough doublings to pass the maximum wait without overflowing. */
private const val MAX_DOUBLINGS = 6L
