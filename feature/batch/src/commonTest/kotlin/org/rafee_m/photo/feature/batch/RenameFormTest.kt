package org.rafee_m.photo.feature.batch

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import org.rafee_m.photo.core.batch.LetterCase
import org.rafee_m.photo.core.batch.NamePattern
import org.rafee_m.photo.core.batch.NoDate
import org.rafee_m.photo.core.batch.NumberRestart
import org.rafee_m.photo.core.batch.OrderBy
import org.rafee_m.photo.core.batch.PatternResult
import org.rafee_m.photo.core.batch.RenameOrder
import org.rafee_m.photo.core.batch.Replacement
import org.rafee_m.photo.core.batch.SameNameStyle
import org.rafee_m.photo.feature.batch.rename.MAX_RECENT
import org.rafee_m.photo.feature.batch.rename.Preview
import org.rafee_m.photo.feature.batch.rename.RenameForm
import org.rafee_m.photo.feature.batch.rename.RenameState
import org.rafee_m.photo.feature.batch.rename.StartPoint
import org.rafee_m.photo.feature.batch.rename.afterEdit
import org.rafee_m.photo.feature.batch.rename.putRecentPattern
import org.rafee_m.photo.feature.batch.rename.putRenameForm
import org.rafee_m.photo.feature.batch.rename.toRecentPatterns
import org.rafee_m.photo.feature.batch.rename.toRenameForm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The rename screen's choices: how they begin, become a rule, are stored, and when a preview belongs to them. */
class RenameFormTest {
    private fun RenameForm.rule() = toRule(assertIs<PatternResult.Valid>(NamePattern.parse(pattern), pattern).pattern)

    private val everything = RenameForm(
        pattern = "Trip {number:010+10}",
        replacements = listOf(Replacement("IMG", ""), Replacement("a, b", "ü 😀", ignoreCase = true)),
        order = RenameOrder(OrderBy.SIZE, ascending = false, byFolder = true),
        restart = NumberRestart.MONTH,
        letterCase = LetterCase.WORDS,
        noDate = NoDate.LEAVE_OUT,
        sameName = SameNameStyle.BRACKETS,
        lowercaseExtension = true,
    )

    @Test
    fun everyStartPointIsReadyToUse() {
        StartPoint.entries.forEach { it.fill(everything, "Trip").rule() }
        assertEquals("{date}_{time}", StartPoint.DATE_AND_TIME.fill(everything, "Trip").pattern)
        assertEquals("Trip_{number}", StartPoint.TEXT_AND_NUMBER.fill(everything, "Trip").pattern)
    }

    /** Leftovers of the way chosen before would change names without a visible reason. */
    @Test
    fun aStartPointClearsWhatBelongsToAnotherOne() {
        val byFolder = StartPoint.FOLDER_AND_NUMBER.fill(RenameForm(), "Trip")
        assertEquals(NumberRestart.FOLDER, byFolder.restart)
        assertEquals(NumberRestart.NEVER, StartPoint.TEXT_AND_NUMBER.fill(byFolder, "Trip").restart)

        val replacing = StartPoint.FIND_AND_REPLACE.fill(RenameForm(), "Trip")
        assertEquals(listOf(Replacement("", "")), replacing.replacements)
        assertEquals(emptyList(), StartPoint.ADD_TEXT.fill(replacing, "Trip").replacements)
        assertEquals(everything.order, StartPoint.ADD_TEXT.fill(everything, "Trip").order, "other choices stay")
    }

    @Test
    fun anotherOrderKeepsTheFoldersApart() {
        val byName = everything.inOrder(RenameOrder(OrderBy.NAME))
        assertEquals(RenameOrder(OrderBy.NAME, ascending = true, byFolder = true), byName.order)
    }

    @Test
    fun theRuleLeavesOutWhatHasNoEffect() {
        assertEquals(NumberRestart.MONTH, everything.rule().restart)
        assertEquals(NumberRestart.NEVER, everything.copy(pattern = "{name}").rule().restart, "photos stay closed")
        assertEquals(emptyList(), RenameForm(replacements = listOf(Replacement("", "x"))).rule().replacements)
    }

    @Test
    fun theLastChoicesAreStoredWhole() {
        val preferences = mutablePreferencesOf().apply { putRenameForm(everything) }
        assertEquals(everything, preferences.toRenameForm())
        preferences.putRenameForm(RenameForm())
        assertEquals(RenameForm(), preferences.toRenameForm())
        assertTrue(preferences.asMap().isEmpty(), "defaults take no room")
    }

    @Test
    fun damagedSettingsReadAsTheDefaults() {
        assertEquals(RenameForm(), mutablePreferencesOf(intPreferencesKey("rename_pattern") to 1).toRenameForm())
        assertEquals(emptyList(), mutablePreferencesOf(intPreferencesKey("rename_recent") to 1).toRecentPatterns())
        val unknown = mutablePreferencesOf(
            stringPreferencesKey("rename_order") to "COLOUR",
            stringPreferencesKey("rename_replacements") to "only one field",
        )
        assertEquals(RenameForm(), unknown.toRenameForm())
    }

    @Test
    fun theLatestPatternsComeFirstAndOnce() {
        val preferences = mutablePreferencesOf()
        listOf("a", "b", "a").forEach(preferences::putRecentPattern)
        assertEquals(listOf("a", "b"), preferences.toRecentPatterns())
        (1..20).forEach { preferences.putRecentPattern("$it") }
        assertEquals(MAX_RECENT, preferences.toRecentPatterns().size)
        assertEquals("20", preferences.toRecentPatterns().first())
    }

    @Test
    fun theFieldTakesNoLineBreaksAndDeletesWordsWhole() {
        fun at(text: String, cursor: Int = text.length) = TextFieldValue(text, TextRange(cursor))
        assertEquals(at("ab", 1), afterEdit(at("ab", 1), at("a\nb", 2)))
        assertEquals(at("a_", 2), afterEdit(at("a_{date}"), at("a_{date")))
        assertEquals(at("a_", 1), afterEdit(at("a_"), at("a_", 1)), "moving the cursor changes nothing")
    }

    /** Typing a character and taking it back must not leave the button off for good. */
    @Test
    fun aPreviewCountsForTheFormAndTheFilesItWasMadeOf() {
        val a = RenameForm("a")
        val state = RenameState(form = a, version = 1, files = 1, preview = Preview(a, 1, emptyList(), renamed = 1))
        assertTrue(state.canRename)
        assertFalse(state.copy(form = RenameForm("b")).canRename)
        assertTrue(state.copy(form = RenameForm("b")).copy(form = RenameForm("a")).canRename)
        assertFalse(state.copy(version = 2).canRename, "the files changed")
        assertFalse(state.copy(form = RenameForm("a{")).canRename)
        assertFalse(state.copy(preview = Preview(a, 1, emptyList(), renamed = 0)).canRename, "nothing to do")
    }
}
