package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.UniversalPlacement
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.TrayPosition
import org.rafee_m.photo.feature.organizer.TrayStyle
import org.rafee_m.photo.feature.organizer.settings.SwiperSettingsScreen
import org.rafee_m.photo.feature.organizer.settings.SwiperSettingsTestTags

/** Settings → Swipe & Organize: every option is offered, grouped, and each control changes exactly its option. */
@RunWith(AndroidJUnit4::class)
class SwiperSettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var config by mutableStateOf(SwiperConfig())
    private var resets = 0
    private var universalOpened = 0
    private var universal by mutableStateOf<List<String>?>(listOf("Family", "Cats"))

    @Before
    fun show() {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                SwiperSettingsScreen(
                    config = config,
                    universalFolders = universal,
                    onBack = {},
                    onChange = { transform -> config = transform(config) },
                    onReset = { resets++ },
                    onOpenUniversalFolders = { universalOpened++ },
                )
            }
        }
    }

    private fun tap(tag: String) = composeRule.onNodeWithTag(tag).performScrollTo().performClick()

    /** Moves a slider as TalkBack would: to [value], then lets go. */
    private fun slide(tag: String, value: Float) {
        composeRule.onNodeWithTag(tag).performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) {
            it(value)
        }
        composeRule.waitForIdle()
    }

    @Test
    fun everyOptionIsOfferedUnderItsCategory() {
        listOf("Gestures", "Image card", "Folder tray", "Preview strip", "New sessions", "Performance").forEach {
            composeRule.onNodeWithText(it).performScrollTo()
                .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        }
        listOf(
            SwiperSettingsTestTags.SWAP, SwiperSettingsTestTags.DISTANCE, SwiperSettingsTestTags.SAME_DISTANCE_UP_DOWN,
            SwiperSettingsTestTags.FLICK,
            SwiperSettingsTestTags.HAPTICS, SwiperSettingsTestTags.FILE_NAME, SwiperSettingsTestTags.DATE,
            SwiperSettingsTestTags.SIZE, SwiperSettingsTestTags.OPEN_BUTTON,
            SwiperSettingsTestTags.FULL_SCREEN_BUTTON, SwiperSettingsTestTags.TRAY,
            SwiperSettingsTestTags.trayPosition(TrayPosition.BOTTOM), SwiperSettingsTestTags.trayStyle(TrayStyle.GRID),
            SwiperSettingsTestTags.gridRows(3), SwiperSettingsTestTags.PAGE_FLIP, SwiperSettingsTestTags.CARRY,
            SwiperSettingsTestTags.STRIP, SwiperSettingsTestTags.STRIP_SIZE, SwiperSettingsTestTags.STRIP_NUMBERS,
            SwiperSettingsTestTags.DEFAULT_SORT, SwiperSettingsTestTags.universalPlacement(UniversalPlacement.START),
            SwiperSettingsTestTags.PICKER_THUMBNAILS,
            SwiperSettingsTestTags.PRELOAD, SwiperSettingsTestTags.RESET,
        ).forEach { composeRule.onNodeWithTag(it).performScrollTo() }
    }

    @Test
    fun switchesAndChoicesChangeOnlyTheirOwnOption() {
        tap(SwiperSettingsTestTags.SWAP)
        tap(SwiperSettingsTestTags.SAME_DISTANCE_UP_DOWN)
        tap(SwiperSettingsTestTags.HAPTICS)
        tap(SwiperSettingsTestTags.FILE_NAME)
        tap(SwiperSettingsTestTags.DATE)
        tap(SwiperSettingsTestTags.SIZE)
        tap(SwiperSettingsTestTags.OPEN_BUTTON)
        tap(SwiperSettingsTestTags.FULL_SCREEN_BUTTON)
        tap(SwiperSettingsTestTags.trayPosition(TrayPosition.BOTTOM))
        tap(SwiperSettingsTestTags.trayStyle(TrayStyle.GRID))
        tap(SwiperSettingsTestTags.gridRows(3))
        tap(SwiperSettingsTestTags.STRIP_NUMBERS)
        tap(SwiperSettingsTestTags.universalPlacement(UniversalPlacement.START))
        tap(SwiperSettingsTestTags.PICKER_THUMBNAILS)
        assertEquals(
            SwiperConfig(
                swapDirections = true,
                sameDistanceUpDown = true,
                haptics = false,
                showFileName = false,
                showDate = false,
                showSize = false,
                showOpenWithButton = false,
                showFullScreenButton = false,
                trayPosition = TrayPosition.BOTTOM,
                trayStyle = TrayStyle.GRID,
                gridRows = 3,
                stripNumbers = false,
                universalPlacement = UniversalPlacement.START,
                pickerThumbnails = true,
            ),
            config,
        )
    }

    @Test
    fun slidersStoreTheirValueWithinItsLimits() {
        slide(SwiperSettingsTestTags.DISTANCE, 0.4f)
        slide(SwiperSettingsTestTags.FLICK, 1000f)
        slide(SwiperSettingsTestTags.PAGE_FLIP, 900f)
        slide(SwiperSettingsTestTags.CARRY, 0.6f)
        slide(SwiperSettingsTestTags.STRIP_SIZE, 64f)
        slide(SwiperSettingsTestTags.PRELOAD, 1f)
        assertEquals(0.4f, config.swipeThreshold, 0.001f)
        assertEquals(1000f, config.flingVelocityDp, 0.5f)
        assertEquals(900L, config.pageFlipDelayMillis)
        assertEquals(0.6f, config.carryThreshold, 0.001f)
        assertEquals(64, config.stripThumbnailDp)
        assertEquals(1, config.preloadCount)
        composeRule.onNodeWithText("40 %").assertExists()
    }

    @Test
    fun theStartingOrderIsChosenFromTheList() {
        tap(SwiperSettingsTestTags.DEFAULT_SORT)
        composeRule.onNodeWithText("Largest first").performClick()
        assertEquals(SortChoice.LARGEST, config.defaultSort)
    }

    @Test
    fun optionsOfAHiddenTrayOrStripAreDisabled() {
        tap(SwiperSettingsTestTags.TRAY)
        tap(SwiperSettingsTestTags.STRIP)
        listOf(SwiperSettingsTestTags.PAGE_FLIP, SwiperSettingsTestTags.CARRY, SwiperSettingsTestTags.STRIP_SIZE)
            .forEach { composeRule.onNodeWithTag(it).performScrollTo().assertIsNotEnabled() }
        composeRule.onNodeWithTag(SwiperSettingsTestTags.gridRows(1)).performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag(SwiperSettingsTestTags.STRIP_NUMBERS).performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag(SwiperSettingsTestTags.FILE_NAME).performScrollTo().assertIsEnabled()
    }

    @Test
    fun theUniversalFoldersAreNamedAndOpenTheirOwnPage() {
        composeRule.onNodeWithText("Family, Cats").performScrollTo()
        tap(SwiperSettingsTestTags.UNIVERSAL_FOLDERS)
        assertEquals(1, universalOpened)
    }

    @Test
    fun theUniversalFoldersLinkSaysNothingUntilTheyAreKnown() {
        universal = null // still being read: neither names nor "None"
        composeRule.onNodeWithText("None", substring = true).assertDoesNotExist()
        universal = emptyList()
        composeRule.onNodeWithText("None", substring = true).performScrollTo()
    }

    @Test
    fun resettingAsksFirst() {
        tap(SwiperSettingsTestTags.RESET)
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(0, resets)
        tap(SwiperSettingsTestTags.RESET)
        composeRule.onNodeWithTag(SwiperSettingsTestTags.CONFIRM_RESET).performClick()
        assertEquals(1, resets)
    }
}
