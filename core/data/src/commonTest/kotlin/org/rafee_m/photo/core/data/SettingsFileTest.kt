package org.rafee_m.photo.core.data

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

/** A settings file that cannot be read gives the defaults at once and keeps trying, so later changes still arrive. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsFileTest {
    private val key = intPreferencesKey("value")

    /** Fails its first [failures] collections, then emits the latest of [file] for good. */
    private fun flakyFile(failures: Int, file: MutableStateFlow<Preferences>): Flow<Preferences> {
        var attempts = 0
        return flow {
            if (attempts++ < failures) throw IOException("disk busy")
            file.collect { emit(it) }
        }
    }

    @Test
    fun aReadErrorGivesTheDefaultsAndLaterValuesStillArrive() = runTest {
        val file = MutableStateFlow(preferencesOf(key to 1))
        val seen = mutableListOf<Preferences>()
        flakyFile(failures = 2, file).recoverReadErrors().onEach { seen += it }.launchIn(backgroundScope)

        runCurrent()
        assertEquals(listOf(emptyPreferences()), seen, "the defaults at once, not a crash or nothing")
        advanceTimeBy(SETTINGS_RETRY_MILLIS * 3 + 1) // first retry after 1 s fails, the second (after 2 s more) works
        assertEquals(listOf(emptyPreferences(), preferencesOf(key to 1)), seen)
        file.value = preferencesOf(key to 2)
        runCurrent()
        assertEquals(preferencesOf(key to 2), seen.last(), "a change made after the error is seen")
    }

    @Test
    fun retriesSlowDownAndNeverStop() = runTest {
        var attempts = 0
        val broken = flow<Preferences> {
            attempts++
            throw IOException("gone")
        }
        broken.recoverReadErrors().launchIn(backgroundScope)
        runCurrent()
        assertEquals(1, attempts)
        advanceTimeBy(63_000 + 1) // tries at 1, 3, 7, 15, 31 and 63 s: the waits double
        assertEquals(7, attempts)
        advanceTimeBy(60_000) // the next wait is capped at a minute (it would be 64 s): a try at 123 s
        assertEquals(8, attempts)
    }
}
