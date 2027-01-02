package org.rafee_m.photo

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.DedupScanner
import org.rafee_m.photo.core.data.DedupScope
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.dedup.AnalysisOptions
import org.rafee_m.photo.core.session.MediaType

/**
 * What a scan keeps in the saved results, over [FakeDedupFiles] and the real database. (In a class with native
 * graphics, Robolectric's native runtime aborted the test process now and then while these ran.)
 */
@RunWith(AndroidJUnit4::class)
class DedupScanCacheTest {
    private val stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
    private val files = FakeDedupFiles()
    private val scanner = DedupScanner(files, stores.hashes)
    private val scope = DedupScope(listOf("/sd"), setOf(MediaType.PHOTO))

    @Test
    fun theScansCpuWorkRunsOffTheCallersThread() = runBlocking {
        // The screen starts a scan from the main thread: fingerprints and keypoints must not be computed there.
        files.photo("/sd/DCIM/1.jpg", FakeDedupFiles.picture(seed = 31), taken = 1_000_000L)
        files.photo("/sd/DCIM/2.jpg", FakeDedupFiles.picture(seed = 32), taken = 1_020_000L)
        val caller = Thread.currentThread()

        scanner.scan(scope, AnalysisOptions())

        assertTrue("decoded and hashed", files.decodeThreads.isNotEmpty())
        assertTrue("never on the caller's thread", caller !in files.decodeThreads)
    }

    @Test
    fun aFilteredOrEmptyListingKeepsTheSavedResultsOfFilesStillThere() = runBlocking {
        val a = files.photo("/sd/DCIM/a.jpg", FakeDedupFiles.picture(seed = 14))
        val b = files.photo("/sd/DCIM/b.jpg", FakeDedupFiles.picture(seed = 15))
        scanner.scan(scope, AnalysisOptions())
        assertEquals(2, stores.hashes.count.first())

        files.notListed += b.path // left out by a filter (videos only, hidden folders off, a smallest size)
        scanner.scan(scope, AnalysisOptions())
        files.notListed += a.path // storage not ready yet: nothing listed
        scanner.scan(scope, AnalysisOptions())
        assertEquals(2, stores.hashes.count.first())
        files.notListed.clear()
        files.decodes = 0
        scanner.scan(scope, AnalysisOptions())

        assertEquals(0, files.decodes)
    }

    /**
     * Removing metadata in place keeps the size, and "Keep the file's date" the date: the saved digest would still call
     * the cleaned photo a byte-identical copy of the one that has its place.
     */
    @Test
    fun aPhotoRewrittenWithTheSameSizeAndDateIsReadAgain() = runBlocking {
        val picture = FakeDedupFiles.picture(seed = 18)
        val photo = files.photo("/sd/DCIM/a.jpg", picture, content = "with place")
        files.photo("/sd/DCIM/b.jpg", picture, content = "with place")
        assertEquals(1, scanner.scan(scope, AnalysisOptions()).analysis.units.count { it.size > 1 })

        files.files -= photo
        files.photo("/sd/DCIM/a.jpg", picture, content = "w/o  place")
        val state = checkNotNull(files.state(photo.path))
        stores.renames.replaced(photo.path, before = state, now = state)

        assertEquals(0, scanner.scan(scope, AnalysisOptions()).analysis.units.count { it.size > 1 })
    }

    @Test
    fun theResultsOfAFileThatIsGoneAreForgotten() = runBlocking {
        files.photo("/sd/DCIM/a.jpg", FakeDedupFiles.picture(seed = 16))
        files.photo("/sd/DCIM/b.jpg", FakeDedupFiles.picture(seed = 17))
        scanner.scan(scope, AnalysisOptions())

        files.deleted += "/sd/DCIM/b.jpg"
        scanner.scan(scope, AnalysisOptions())

        assertEquals(1, stores.hashes.count.first())
    }

    @Test
    fun keypointVerdictsAreSavedWithTheOtherResults() = runBlocking {
        // Two different pictures of one folder taken 20 s apart: a same-scene candidate that ORB judges.
        files.photo("/sd/DCIM/1.jpg", FakeDedupFiles.picture(seed = 31), taken = 1_000_000L)
        files.photo("/sd/DCIM/2.jpg", FakeDedupFiles.picture(seed = 32), taken = 1_020_000L)
        scanner.scan(scope, AnalysisOptions())
        assertTrue("keypoints were read", files.decodes > 2)
        files.decodes = 0

        scanner.scan(scope, AnalysisOptions())

        assertEquals("fingerprints and the verdict came from the saved results", 0, files.decodes)
    }

    @Test
    fun aSavedVerdictHoldsOnlyWhileBothPhotosAreUnchanged() = runBlocking {
        files.photo("/sd/DCIM/1.jpg", FakeDedupFiles.picture(seed = 31), taken = 1_000_000L)
        files.photo("/sd/DCIM/2.jpg", FakeDedupFiles.picture(seed = 32), taken = 1_020_000L)
        scanner.scan(scope, AnalysisOptions())

        for (changed in listOf("/sd/DCIM/1.jpg", "/sd/DCIM/2.jpg")) {
            files.change(changed)
            files.decodes = 0
            scanner.scan(scope, AnalysisOptions())
            assertEquals("$changed: one fingerprint, then the keypoints of both", 3, files.decodes)
        }
    }
}
