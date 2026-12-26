package org.rafee_m.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.dedup.locations.LocationStep
import org.rafee_m.photo.feature.dedup.locations.LocationStepActions
import org.rafee_m.photo.feature.dedup.locations.LocationStepState
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.review.ReviewScreen
import org.rafee_m.photo.feature.organizer.review.ReviewScreenState
import org.rafee_m.photo.feature.organizer.review.ReviewState
import org.rafee_m.photo.feature.organizer.sessions.SessionsScreen
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreen
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreenState
import org.rafee_m.photo.feature.organizer.swipe.SwipeState
import org.rafee_m.photo.feature.organizer.swipe.rememberDeckState
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The narrowest phones, also with large text: a top bar is of one height, and what does not fit in it was cut off. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measuring
@Config(qualifiers = "w320dp-h700dp")
class TopBarsOnSmallPhonesTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(fontScale: Float, content: @Composable () -> Unit) = composeRule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            PhotoTheme(dynamicColor = false) { content() }
        }
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.single()
    }

    /** Every word is there, and all of it inside the bar. */
    private fun assertWholeTitle(title: String) {
        val node = composeRule.onNodeWithText(title)
        val layout = node.layout()
        val bounds = node.top()..node.top() + node.fetchSemanticsNode().size.height
        assertFalse("\"$title\" ends with an ellipsis", layout.isLineEllipsized(layout.lineCount - 1))
        assertFalse("lines of \"$title\" are hidden", layout.didOverflowHeight)
        assertTrue("\"$title\" is at $bounds", bounds.start >= 0f && bounds.endInclusive <= BAR_HEIGHT)
    }

    @Test
    fun aLongTitleIsWhole() {
        val state = LocationStepState().withStored(listOf("/sd/Cats")).add(listOf("/sd/Dogs"))
        show(LARGE_FONT) { LocationStep(state, emptyList(), false, LocationStepActions({}, {}, {}, {}, {}, {}, {})) }
        assertWholeTitle("Predefined search locations")
    }

    @Test
    fun aTitleOfTwoWordsIsWhole() {
        show(LARGE_FONT) { SessionsScreen(emptyList(), {}, {}, {}, {}, { _, _ -> }, {}) }
        assertWholeTitle("Swipe & Organize")
    }

    /** A session's name is the user's: any length. */
    @Test
    fun aLongSessionNameKeepsToItsLineInTheReview() {
        val name = "Camera and all the screenshots of last summer"
        val state = ReviewScreenState.Ready(ReviewState(name, emptyList(), emptyList(), 0, 0, 0))
        show(1f) { ReviewScreen(state, onBack = {}, onChange = { _, _, _ -> }) }
        assertEquals(1, composeRule.onNodeWithText(name).layout().lineCount)
    }

    @Test
    fun theCountsOfTheSwipeScreenAreWhole() = assertCountsAreWhole(1f)

    @Test
    fun theCountsOfTheSwipeScreenAreWholeInLargeText() = assertCountsAreWhole(LARGE_FONT)

    private fun assertCountsAreWhole(fontScale: Float) {
        val state = SwipeState(
            name = "Camera", current = null, upcoming = emptyList(), total = 1596, undecided = 1568, kept = 25,
            deleted = 3, moved = 12, canUndo = true,
        )
        show(fontScale) {
            val screen = SwipeScreenState.Ready(state)
            SwipeScreen(screen, SwiperConfig(), rememberDeckState(), {}, {}, {}, onSort = {}, onOpenSettings = {})
        }
        val progress = composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        // The line right below the bar; for TalkBack its node reaches 10 dp above and below it.
        val barEnd = progress.fetchSemanticsNode().let { it.positionInRoot.y + it.size.height / 2 }
        assertTrue("the name starts above the bar", composeRule.onNodeWithText("Camera").top() >= 0f)
        listOf("1568 left", " 25", " 3", " 12").forEach { text ->
            val node = composeRule.onNodeWithText(text).assertTextFits()
            val bottom = node.top() + node.fetchSemanticsNode().size.height
            assertTrue("\"$text\" ends at $bottom, the bar at $barEnd", bottom <= barEnd)
        }
    }

    private fun SemanticsNodeInteraction.top() = fetchSemanticsNode().positionInRoot.y

    private companion object {
        const val LARGE_FONT = 1.5f

        /** dp and px are one here (mdpi). */
        const val BAR_HEIGHT = 64f
    }
}
