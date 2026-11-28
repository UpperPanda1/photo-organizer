package org.rafee_m.photo.core.dedup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MarksTest {
    private val keeper = SetMember(file("/DCIM/a.jpg", size = 3_000), MemberRole.KEEPER, 0, null)
    private val copy = SetMember(file("/WhatsApp/a.jpg", size = 3_000), MemberRole.COPY, 0, null)
    private val other = SetMember(file("/Download/b.jpg", size = 500), MemberRole.OTHER, 6, null)
    private val set = DuplicateSet(SetKind.SIMILAR, listOf(keeper, copy, other))

    @Test
    fun exactCopiesAreMarkedAndOtherPhotosOnlySuggested() {
        val marks = SetMarks(set, emptyMap(), MarkDefaults())

        assertEquals(listOf(copy.file), marks.deletedFiles)
        assertEquals(3_000L, marks.freedBytes)
        assertTrue(marks.isOpenSuggestion(other.file.path, emptyMap()))
    }

    @Test
    fun theSettingsDecideWhatStartsMarked() {
        assertEquals(emptyList(), SetMarks(set, emptyMap(), MarkDefaults(markExactCopies = false)).deletedFiles)
        assertEquals(
            listOf(copy.file, other.file),
            SetMarks(set, emptyMap(), MarkDefaults(markSuggestions = true)).deletedFiles
        )
    }

    @Test
    fun theUsersChoiceWins() {
        val marks = SetMarks(set, mapOf(copy.file.path to true, other.file.path to false), MarkDefaults())

        assertEquals(listOf(other.file), marks.deletedFiles)
        assertFalse(marks.isOpenSuggestion(other.file.path, mapOf(other.file.path to false)))
    }

    @Test
    fun oneMemberAlwaysStays() {
        val everything = set.members.associate { it.file.path to false }
        val marks = SetMarks(set, everything, MarkDefaults())

        assertEquals(listOf(keeper.file), marks.keptFiles)
    }

    @Test
    fun theLastKeptMemberCannotBeDeleted() {
        val marks = SetMarks(set, mapOf(copy.file.path to false, other.file.path to false), MarkDefaults())

        assertFalse(marks.canDelete(keeper.file.path))
        assertTrue(marks.canDelete(copy.file.path))
    }
}
