package org.rafee_m.photo

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertTrue

/** The text [text] inside the element tagged [tag] (unmerged: a button merges its label into itself). */
fun ComposeContentTestRule.onTextIn(tag: String, text: String): SemanticsNodeInteraction =
    onNode(hasText(text) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)

/**
 * The text is shown whole: its natural width fits the width it was given and no line is hidden, so it is not cut,
 * ended with "…" or wrapped away. Only meaningful under `@GraphicsMode(NATIVE)`: Robolectric's default graphics mode
 * does not measure real text. (`hasVisualOverflow` cannot tell: a paragraph is laid out at the full width allowed,
 * wider than a short label's node, which then counts as "overflowing".)
 */
fun SemanticsNodeInteraction.assertTextFits(): SemanticsNodeInteraction {
    val layouts = mutableListOf<TextLayoutResult>()
    fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
    val layout = layouts.single()
    val natural = layout.multiParagraph.intrinsics.maxIntrinsicWidth
    assertTrue(
        "\"${layout.layoutInput.text}\" does not fit: it needs $natural px, has ${layout.size.width} px; " +
            "lines hidden: ${layout.didOverflowHeight}",
        natural <= layout.size.width + ROUNDING && !layout.didOverflowHeight,
    )
    return this
}

/** A node's width is whole pixels; a text's natural width is not. */
private const val ROUNDING = 0.5f
