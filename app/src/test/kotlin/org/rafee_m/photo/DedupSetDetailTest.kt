package org.rafee_m.photo

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.rafee_m.photo.feature.dedup.results.Compare
import org.rafee_m.photo.feature.dedup.results.SetDetail
import org.rafee_m.photo.feature.dedup.results.SetDetailActions
import org.rafee_m.photo.feature.dedup.results.SetUi
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** One set's page and the two-photo comparison: what they show for each kind and what they report. */
@RunWith(AndroidJUnit4::class)
class DedupSetDetailTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reported = mutableListOf<String>()

    private val actions = SetDetailActions(
        onClose = { reported += "close" },
        onPrevious = { reported += "previous" },
        onNext = { reported += "next" },
        onKeep = { path, keep -> reported += "keep:$path=$keep" },
        onAccept = { reported += "accept" },
        onNotDuplicates = { reported += "notDuplicates" },
        onCompare = { a, b -> reported += "compare:$a|$b" },
    )

    private fun show(set: SetUi, position: Int = 0, count: Int = 3) = composeRule.setContent {
        PhotoTheme(dynamicColor = false) { SetDetail(set, position, count, actions) }
    }

    private fun row(path: String) = composeRule.onNodeWithTag(DedupTestTags.DETAIL_LIST)
        .performScrollToNode(hasTestTag(DedupTestTags.row(path)))

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measuring
    fun theBarsLabelsShowWholeOnA360DpPhone() {
        show(DedupSamples.similar)
        composeRule.onTextIn(DedupTestTags.ACCEPT, "Accept suggestions").assertTextFits()
        composeRule.onTextIn(DedupTestTags.NOT_DUPLICATES, "Not duplicates").assertTextFits()
    }

    @Test
    fun aSimilarSetOffersEachChoiceAndReportsIt() {
        val copy = DedupSamples.similar.members[1].file.path
        val keeper = DedupSamples.similar.keeper.file.path
        show(DedupSamples.similar)

        composeRule.onNodeWithText("Similar photos · set 1 of 3").assertExists()
        composeRule.onNodeWithTag(DedupTestTags.DETAIL_PREVIOUS).assertIsNotEnabled()
        row(copy)
        composeRule.onNodeWithTag(DedupTestTags.delete(copy)).assertTextEquals("Delete?").performClick()
        row(keeper)
        composeRule.onNodeWithTag(DedupTestTags.keep(keeper)).assertIsSelected()
        composeRule.onNodeWithTag(DedupTestTags.delete(keeper)).assertIsNotEnabled() // one photo always stays
        composeRule.onNodeWithTag(DedupTestTags.NOT_DUPLICATES).performClick()
        composeRule.onNodeWithTag(DedupTestTags.ACCEPT).performClick()
        composeRule.onNodeWithTag(DedupTestTags.DONE_NEXT).assertTextEquals("Done · next set").performClick()
        composeRule.onNodeWithTag(DedupTestTags.DETAIL_NEXT).assertIsEnabled().performClick()

        assertEquals(listOf("keep:$copy=false", "notDuplicates", "accept", "next", "next"), reported)
    }

    @Test
    fun exactCopiesCannotBeCalledNotDuplicatesAndTheLastSetIsDone() {
        val copy = DedupSamples.exact.members[1].file.path
        show(DedupSamples.exact, position = 2, count = 3)

        composeRule.onNodeWithTag(DedupTestTags.NOT_DUPLICATES).assertDoesNotExist()
        composeRule.onNodeWithTag(DedupTestTags.DETAIL_NEXT).assertIsNotEnabled()
        composeRule.onNodeWithTag(DedupTestTags.DONE_NEXT).assertTextEquals("Done")
        row(copy)
        composeRule.onNodeWithTag(DedupTestTags.delete(copy)).assertIsSelected()
        composeRule.onNodeWithTag(DedupTestTags.keep(copy)).performClick()

        assertEquals(listOf("keep:$copy=true"), reported)
    }

    @Test
    fun compareStartsFromTheKeeperAndTheShownPhoto() {
        val members = DedupSamples.similar.members
        show(DedupSamples.similar)

        row(members[2].file.path)
        composeRule.onNodeWithTag(DedupTestTags.row(members[2].file.path)).performClick() // preview it
        composeRule.onNodeWithTag(DedupTestTags.DETAIL_LIST).performScrollToNode(hasTestTag(DedupTestTags.COMPARE))
        composeRule.onNodeWithTag(DedupTestTags.COMPARE).performClick()

        assertEquals(listOf("compare:${members[0].file.path}|${members[2].file.path}"), reported)
    }

    @Test
    fun compareReportsEachChoice() {
        val (a, b) = DedupSamples.similar.members
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                Compare(a, b, { reported += "close" }, { reported += "a" }, { reported += "both" }, { reported += "b" })
            }
        }

        composeRule.onNodeWithTag(DedupTestTags.KEEP_A).performClick()
        composeRule.onNodeWithTag(DedupTestTags.KEEP_BOTH).performClick()
        composeRule.onNodeWithTag(DedupTestTags.KEEP_B).performClick()

        assertEquals(listOf("a", "both", "b"), reported)
    }
}
