package org.rafee_m.photo.core.dedup

import kotlin.test.Test
import kotlin.test.assertEquals

class ApplyCheckTest {
    private val victim = file("/WhatsApp/a.jpg", size = 100, modified = 10_000)
    private val keeper = file("/DCIM/a.jpg", size = 100, modified = 20_000)
    private val notSame = { _: String, _: String -> false }

    private fun check(now: FileState?, keptNow: FileState?, same: (String, String) -> Boolean = notSame) =
        ApplyCheck.check(victim, now, listOf(keeper to keptNow), same)

    @Test
    fun anUnchangedFileWithItsKeeperThereMayGo() {
        assertEquals(DeleteCheck.OK, check(FileState(100, 10_000), FileState(100, 20_000)))
    }

    @Test
    fun datesCompareToTheSecond() {
        assertEquals(DeleteCheck.OK, check(FileState(100, 10_999), FileState(100, 20_500)))
    }

    @Test
    fun aFileAlreadyGoneIsReported() {
        assertEquals(DeleteCheck.GONE, check(null, FileState(100, 20_000)))
    }

    @Test
    fun aFileChangedSinceTheScanStays() {
        assertEquals(DeleteCheck.CHANGED, check(FileState(101, 10_000), FileState(100, 20_000)))
        assertEquals(DeleteCheck.CHANGED, check(FileState(100, 12_000), FileState(100, 20_000)))
    }

    @Test
    fun withoutItsKeeperAFileStays() {
        assertEquals(DeleteCheck.NO_KEEPER, check(FileState(100, 10_000), null))
        assertEquals(DeleteCheck.NO_KEEPER, check(FileState(100, 10_000), FileState(5, 20_000)))
    }

    @Test
    fun aKeeperThatIsTheSameFileByAnotherPathDoesNotCount() {
        assertEquals(DeleteCheck.NO_KEEPER, check(FileState(100, 10_000), FileState(100, 20_000)) { _, _ -> true })
    }
}
