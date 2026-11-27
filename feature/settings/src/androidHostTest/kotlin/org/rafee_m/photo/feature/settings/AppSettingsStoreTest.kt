package org.rafee_m.photo.feature.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath
import org.rafee_m.photo.core.data.SETTINGS_FILE_NAME
import org.rafee_m.photo.core.data.openSettingsDataStore
import org.rafee_m.photo.core.designsystem.theme.ThemePalette
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The app settings on a real preferences file. */
class AppSettingsStoreTest {
    private val dir: File = Files.createTempDirectory("settings").toFile()
    private val file = File(dir, SETTINGS_FILE_NAME)

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    /** Opens the file, runs [block] with a store on it, and closes it again (one open store per file at a time). */
    private fun <T> withStore(block: suspend (AppSettingsStore) -> T): T {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        return try {
            runBlocking { block(AppSettingsStore(openSettingsDataStore(file.toOkioPath(), scope))) }
        } finally {
            // DataStore frees the file only once its scope has finished, not when cancel() returns.
            runBlocking { scope.coroutineContext.job.cancelAndJoin() }
        }
    }

    @Test
    fun aChangeIsKeptAfterReopening() {
        withStore { it.update { settings -> settings.copy(themeMode = ThemeMode.DARK, palette = ThemePalette.BLUE) } }
        val reopened = withStore { it.settings.first() }
        assertEquals(AppSettings(themeMode = ThemeMode.DARK, palette = ThemePalette.BLUE), reopened)
    }

    @Test
    fun aDamagedFileStartsOverWithTheDefaultsAndCanBeWrittenAgain() {
        file.writeText("not a preferences file")
        withStore { store ->
            assertEquals(AppSettings(), store.settings.first())
            store.update { it.copy(pureBlack = true) }
            assertEquals(true, store.settings.first().pureBlack)
        }
    }
}
