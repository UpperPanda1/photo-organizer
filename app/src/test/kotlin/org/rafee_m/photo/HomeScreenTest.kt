package org.rafee_m.photo

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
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
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.home.HomeScreen
import org.rafee_m.photo.feature.home.HomeTestTags

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clicks = mutableListOf<String>()

    @Before
    fun showHome() {
        composeRule.setContent {
            PhotoTheme {
                HomeScreen(
                    onOpenOrganizer = { clicks += "organizer" },
                    onOpenDeduplicator = { clicks += "deduplicator" },
                    onOpenBatchTools = { clicks += "batch" },
                    onOpenSettings = { clicks += "settings" },
                )
            }
        }
    }

    @Test
    fun showsEveryToolCardAndSettings() {
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).assertIsDisplayed().assertHasClickAction()
        composeRule.onNodeWithTag(HomeTestTags.DEDUPLICATOR_CARD).assertIsDisplayed().assertHasClickAction()
        composeRule.onNodeWithTag(HomeTestTags.SETTINGS_BUTTON).assertIsDisplayed().assertHasClickAction()
        composeRule.onNodeWithText("Swipe & Organize").assertIsDisplayed()
        composeRule.onNodeWithText("Find Duplicates").assertIsDisplayed()
        composeRule.onNodeWithText("Batch tools").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun organizerCardReportsOnlyItsOwnClick() {
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        assertEquals(listOf("organizer"), clicks)
    }

    @Test
    fun deduplicatorCardReportsOnlyItsOwnClick() {
        composeRule.onNodeWithTag(HomeTestTags.DEDUPLICATOR_CARD).performClick()
        assertEquals(listOf("deduplicator"), clicks)
    }

    @Test
    fun batchCardReportsOnlyItsOwnClick() {
        composeRule.onNodeWithTag(HomeTestTags.BATCH_CARD).performScrollTo().performClick()
        assertEquals(listOf("batch"), clicks)
    }

    @Test
    fun settingsButtonReportsOnlyItsOwnClick() {
        composeRule.onNodeWithTag(HomeTestTags.SETTINGS_BUTTON).performClick()
        assertEquals(listOf("settings"), clicks)
    }
}
