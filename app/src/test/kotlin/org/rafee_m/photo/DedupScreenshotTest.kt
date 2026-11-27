package org.rafee_m.photo

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.ScanProgress
import org.rafee_m.photo.core.data.ScanStep
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.results.ResultsActions
import org.rafee_m.photo.feature.dedup.results.ResultsScreen
import org.rafee_m.photo.feature.dedup.results.ResultsState
import org.rafee_m.photo.feature.dedup.sessions.DedupSessionsScreen
import org.rafee_m.photo.feature.dedup.settings.DedupSettingsScreen
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Golden images of the Find Duplicates screens. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class DedupScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsLight() {
        composeRule.setContent {
            PhotoTheme(darkTheme = false, dynamicColor = false) {
                DedupSettingsScreen(
                    config = DedupConfig(),
                    savedCount = 18_300,
                    onBack = {},
                    onChange = {},
                    onClearSaved = {},
                    onReset = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/dedup_settings_light.png")
    }

    private val noActions = ResultsActions({}, {}, {}, {}, {}, {}, {}, {})

    private fun capture(name: String, dark: Boolean = false, content: @androidx.compose.runtime.Composable () -> Unit) {
        composeRule.setContent { PhotoTheme(darkTheme = dark, dynamicColor = false) { content() } }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun resultsLight() = capture("dedup_results_light") {
        ResultsScreen("Camera +1", ResultsState.Ready(DedupSamples.results()), noActions)
    }

    @Test
    fun resultsDark() = capture("dedup_results_dark", dark = true) {
        ResultsScreen("Camera +1", ResultsState.Ready(DedupSamples.results()), noActions)
    }

    @Test
    fun scanningLight() = capture("dedup_scanning_light") {
        ResultsScreen(
            "Camera +1",
            ResultsState.Scanning(ScanProgress(ScanStep.FINGERPRINTS, 1204, 4812, 3600)),
            noActions
        )
    }

    @Test
    fun sessionsLight() = capture("dedup_sessions_light") {
        DedupSessionsScreen(
            sessions = listOf(
                DedupSamples.session(1, "Camera +1", scanned = true, sets = 46, bytes = 182_000_000),
                DedupSamples.session(2, "Pictures", scanned = false),
            ),
            onBack = {},
            onNewScan = {},
            onOpenSession = {},
            onOpenSettings = {},
            onRename = { _, _ -> },
            onDelete = {},
        )
    }
}
