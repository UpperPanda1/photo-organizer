package org.rafee_m.photo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.home.HomeScreen
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Golden-image tests. Images live in app/src/test/screenshots.
 * Re-record after an intended visual change with `./gradlew :app:recordRoborazziDebug`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class HomeScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(name: String, darkTheme: Boolean, fontScale: Float = 1f) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                // Fixed palette: wallpaper colours would make the image depend on the machine.
                PhotoTheme(darkTheme = darkTheme, dynamicColor = false) {
                    HomeScreen(onOpenOrganizer = {}, onOpenDeduplicator = {}, onOpenSettings = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun homeLight() = capture("home_light", darkTheme = false)

    @Test
    fun homeDark() = capture("home_dark", darkTheme = true)

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun homeSmallScreenLargeFont() = capture("home_small_large_font", darkTheme = false, fontScale = LARGE_FONT)
}

private const val PHONE = "w411dp-h891dp-xxhdpi"
private const val SMALL_PHONE = "w320dp-h533dp-xhdpi"
private const val LARGE_FONT = 1.5f
