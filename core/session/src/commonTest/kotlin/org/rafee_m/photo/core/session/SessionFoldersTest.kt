package org.rafee_m.photo.core.session

import kotlin.test.Test
import kotlin.test.assertEquals

/** Which folders a new session's tray starts with: the chosen ones plus, unless left out, the universal ones. */
class SessionFoldersTest {
    @Test
    fun universalFoldersGoAtTheEndOrAtTheStartInTheirOwnOrder() {
        assertEquals(listOf(1L, 2L, 9L, 8L), sessionFolderIds(listOf(1, 2), listOf(9, 8), UniversalPlacement.END))
        assertEquals(listOf(9L, 8L, 1L, 2L), sessionFolderIds(listOf(1, 2), listOf(9, 8), UniversalPlacement.START))
    }

    @Test
    fun aFolderThatIsBothChosenAndUniversalAppearsOnce() {
        assertEquals(listOf(1L, 9L, 8L), sessionFolderIds(listOf(1, 9), listOf(9, 8), UniversalPlacement.END))
        assertEquals(listOf(9L, 8L, 1L), sessionFolderIds(listOf(1, 9), listOf(9, 8), UniversalPlacement.START))
    }

    @Test
    fun withoutUniversalFoldersOnlyTheChosenOnes() {
        assertEquals(listOf(1L, 2L), sessionFolderIds(listOf(1, 2), emptyList(), UniversalPlacement.END))
        assertEquals(emptyList(), sessionFolderIds(emptyList(), emptyList(), UniversalPlacement.START))
    }
}
