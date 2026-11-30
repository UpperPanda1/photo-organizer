package org.rafee_m.photo

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertFalse

/** The text [text] inside the element tagged [tag] (unmerged: a button merges its label into itself). */
fun ComposeContentTestRule.onTextIn(tag: String, text: String): SemanticsNodeInteraction =
    onNode(hasText(text) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)

/** The text is shown whole: not cut off, wrapped away or ended with "…" (its laid-out text says so). */
fun SemanticsNodeInteraction.assertTextFits(): SemanticsNodeInteraction {
    val layouts = mutableListOf<TextLayoutResult>()
    fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
    val layout = layouts.single()
    assertFalse("\"${layout.layoutInput.text}\" does not fit", layout.hasVisualOverflow)
    return this
}
