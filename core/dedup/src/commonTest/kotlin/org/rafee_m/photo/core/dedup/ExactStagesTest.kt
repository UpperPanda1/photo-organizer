package org.rafee_m.photo.core.dedup

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExactStagesTest {
    private val big = 3 * DedupParameters.SAMPLE_BYTES

    @Test
    fun filesOfUniqueSizesAreNeverOpened() = runTest {
        val a = contentFile("/a.jpg", "x".repeat(big))
        val b = contentFile("/b.jpg", "x".repeat(big + 1))
        val digests = FakeDigests(mapOf(a.path to "x".repeat(big), b.path to "x".repeat(big + 1)))

        assertEquals(emptyList(), ExactStages.find(listOf(a, b), digests))
        assertEquals(0L, digests.bytesRead)
    }

    @Test
    fun equalSizeFilesThatDifferAtTheStartAreToldApartByTheirSamplesOnly() = runTest {
        val one = "a" + "x".repeat(big - 1)
        val two = "b" + "x".repeat(big - 1)
        val digests = FakeDigests(mapOf("/1.jpg" to one, "/2.jpg" to two))

        val groups = ExactStages.find(listOf(contentFile("/1.jpg", one), contentFile("/2.jpg", two)), digests)

        assertEquals(emptyList(), groups)
        assertEquals(listOf<String>(), digests.fullyRead)
        assertEquals(2L * 2 * DedupParameters.SAMPLE_BYTES, digests.bytesRead)
    }

    @Test
    fun filesThatDifferOnlyInTheMiddleNeedTheFullDigest() = runTest {
        val half = big / 2
        val one = "x".repeat(half) + "a" + "x".repeat(big - half - 1)
        val two = "x".repeat(half) + "b" + "x".repeat(big - half - 1)
        val digests = FakeDigests(mapOf("/1.jpg" to one, "/2.jpg" to two))

        val groups = ExactStages.find(listOf(contentFile("/1.jpg", one), contentFile("/2.jpg", two)), digests)

        assertEquals(emptyList(), groups)
        assertEquals(listOf("/1.jpg", "/2.jpg"), digests.fullyRead.sorted())
    }

    @Test
    fun identicalFilesAreGroupedAfterOneFullReadEach() = runTest {
        val content = "photo".repeat(big)
        val files = listOf(contentFile("/DCIM/a.jpg", content), contentFile("/WhatsApp/a.jpg", content))
        val digests = FakeDigests(files.associate { it.path to content })

        val groups = ExactStages.find(files, digests)

        assertEquals(listOf(files), groups)
        assertEquals(2, digests.fullyRead.size)
    }

    @Test
    fun smallIdenticalFilesAreGroupedByTheirSampleAloneWhichCoversThem() = runTest {
        val content = "s".repeat(2 * DedupParameters.SAMPLE_BYTES)
        val files = listOf(contentFile("/a.png", content), contentFile("/b.png", content))
        val digests = FakeDigests(files.associate { it.path to content })

        assertEquals(listOf(files), ExactStages.find(files, digests))
        assertEquals(emptyList(), digests.fullyRead)
    }

    @Test
    fun smallFilesThatDifferAnywhereAreNotGrouped() = runTest {
        val one = "s".repeat(DedupParameters.SAMPLE_BYTES) + "a" + "s".repeat(DedupParameters.SAMPLE_BYTES - 1)
        val two = "s".repeat(DedupParameters.SAMPLE_BYTES) + "b" + "s".repeat(DedupParameters.SAMPLE_BYTES - 1)
        val digests = FakeDigests(mapOf("/1" to one, "/2" to two))

        assertEquals(emptyList(), ExactStages.find(listOf(contentFile("/1", one), contentFile("/2", two)), digests))
    }

    @Test
    fun anUnreadableFileIsLeftOutAndTheOthersStillGroup() = runTest {
        val content = "c".repeat(big)
        val files = listOf(contentFile("/a", content), contentFile("/b", content), contentFile("/gone", content))
        val digests = FakeDigests(mapOf("/a" to content, "/b" to content))

        assertEquals(listOf(files.take(2)), ExactStages.find(files, digests))
    }

    @Test
    fun emptyFilesAreNotDuplicatesOfEachOther() = runTest {
        val files = listOf(contentFile("/a", ""), contentFile("/b", ""))

        assertEquals(emptyList(), ExactStages.find(files, FakeDigests(mapOf("/a" to "", "/b" to ""))))
    }

    @Test
    fun progressReportsEveryFileOfEachStage() = runTest {
        val content = "p".repeat(big)
        val files = (1..3).map { contentFile("/$it", content) }
        val reports = mutableListOf<Triple<ExactStages.Stage, Int, Int>>()

        ExactStages.find(files, FakeDigests(files.associate { it.path to content })) { stage, done, total ->
            reports += Triple(stage, done, total)
        }

        assertTrue(Triple(ExactStages.Stage.SAMPLE, 3, 3) in reports)
        assertTrue(Triple(ExactStages.Stage.FULL, 3, 3) in reports)
    }
}
