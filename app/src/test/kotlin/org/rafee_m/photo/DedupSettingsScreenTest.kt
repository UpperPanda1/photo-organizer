package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.dedup.KeeperRule
import org.rafee_m.photo.core.dedup.ScreenshotRule
import org.rafee_m.photo.core.dedup.SimilarityLevel
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.PhotoSort
import org.rafee_m.photo.feature.dedup.SetSort
import org.rafee_m.photo.feature.dedup.settings.DedupSettingsScreen
import org.rafee_m.photo.feature.dedup.settings.DedupSettingsTestTags as Tags

/** Settings → Find Duplicates: every option is offered, grouped, and each control changes exactly its option. */
@RunWith(AndroidJUnit4::class)
class DedupSettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var config by mutableStateOf(DedupConfig())
    private var locations by mutableStateOf<List<String>?>(emptyList())
    private var opened = 0
    private var cleared = 0
    private var resets = 0

    @Before
    fun show() {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                DedupSettingsScreen(
                    config = config,
                    savedCount = 18_300,
                    searchLocations = locations,
                    onOpenSearchLocations = { opened++ },
                    onBack = {},
                    onChange = { transform -> config = transform(config) },
                    onClearSaved = { cleared++ },
                    onReset = { resets++ },
                )
            }
        }
    }

    private fun tap(tag: String) = composeRule.onNodeWithTag(tag).performScrollTo().performClick()

    /** Changes one option through [act] and checks that only [expected] changed. */
    private fun changes(expected: DedupConfig, act: () -> Unit) {
        val before = config
        act()
        composeRule.waitForIdle()
        assertEquals(expected, config)
        config = before
    }

    @Test
    fun predefinedSearchLocationsAreNamedUnderWhereToLookAndOpenTheirPage() {
        composeRule.onNodeWithText("None: each scan checks only what you pick").assertIsDisplayed()
        locations = listOf("/sd/DCIM/Camera", "/sd/WhatsApp")
        composeRule.onNodeWithText("Camera, WhatsApp").assertIsDisplayed()
        tap(Tags.SEARCH_LOCATIONS)
        assertEquals(1, opened)
        locations = null // not read yet: no "None" for a moment
        composeRule.onNodeWithText("None: each scan checks only what you pick").assertDoesNotExist()
    }

    @Test
    fun everyOptionIsOfferedUnderItsCategory() {
        listOf("Where to look", "What to find", "How alike", "Which copy to keep", "Results", "Saved scan data")
            .forEach {
                composeRule.onNodeWithText(it).performScrollTo()
                    .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            }
        composeRule.onNodeWithText("18300 photos · rescans read only new and changed files").performScrollTo()
    }

    @Test
    fun eachSwitchChangesExactlyItsOption() {
        val d = DedupConfig()
        changes(d.copy(includeHidden = false)) { tap(Tags.HIDDEN) }
        changes(d.copy(findSimilar = false)) { tap(Tags.SIMILAR) }
        changes(d.copy(findEdited = false)) { tap(Tags.EDITED) }
        changes(d.copy(findScene = false)) { tap(Tags.SCENE) }
        changes(d.copy(rotations = true)) { tap(Tags.ROTATIONS) }
        changes(d.copy(preferCameraFolder = false)) { tap(Tags.CAMERA_FOLDER) }
        changes(d.copy(markExactCopies = false)) { tap(Tags.MARK_EXACT) }
        changes(d.copy(markSuggestions = true)) { tap(Tags.MARK_SUGGESTIONS) }
    }

    @Test
    fun eachSegmentedChoiceChangesExactlyItsOption() {
        val d = DedupConfig()
        changes(d.copy(screenshots = ScreenshotRule.SKIP)) { tap(Tags.option(Tags.SCREENSHOTS, ScreenshotRule.SKIP)) }
        changes(d.copy(level = SimilarityLevel.LOOSE)) { tap(Tags.option(Tags.LEVEL, SimilarityLevel.LOOSE)) }
        changes(d.copy(sortSets = SetSort.SIZE)) { tap(Tags.option(Tags.SORT_SETS, SetSort.SIZE)) }
    }

    @Test
    fun eachListChoiceChangesExactlyItsOption() {
        val d = DedupConfig()
        changes(d.copy(minSizeBytes = 1_000_000)) {
            tap(Tags.MIN_SIZE)
            composeRule.onNodeWithTag("${Tags.MIN_SIZE}_1000000").performClick()
        }
        changes(d.copy(sceneSpanSeconds = 120)) {
            tap(Tags.SPAN)
            composeRule.onNodeWithTag("${Tags.SPAN}_120").performClick()
        }
        changes(d.copy(firstRule = KeeperRule.OLDER)) {
            tap(Tags.FIRST_RULE)
            composeRule.onNodeWithTag(Tags.option(Tags.FIRST_RULE, KeeperRule.OLDER)).performClick()
        }
        changes(d.copy(sortInSet = PhotoSort.NEWEST)) {
            tap(Tags.SORT_IN_SET)
            composeRule.onNodeWithTag(Tags.option(Tags.SORT_IN_SET, PhotoSort.NEWEST)).performClick()
        }
    }

    @Test
    fun clearAndResetAskFirst() {
        tap(Tags.CLEAR)
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(0, cleared)
        tap(Tags.CLEAR)
        composeRule.onNodeWithTag(Tags.CONFIRM).assertTextEquals("Clear").performClick()
        assertEquals(1, cleared)

        tap(Tags.RESET)
        composeRule.onNodeWithTag(Tags.CONFIRM).assertTextEquals("Reset").performClick()
        assertEquals(1, resets)
    }

    @Test
    fun similarOptionsAreGreyedWhileSimilarPhotosAreOff() {
        config = DedupConfig(findSimilar = false)
        tap(Tags.option(Tags.LEVEL, SimilarityLevel.LOOSE))
        composeRule.waitForIdle()
        assertEquals(SimilarityLevel.CLOSE, config.level)
    }
}
