package org.rafee_m.photo

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.dedup.DedupConfig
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
}
