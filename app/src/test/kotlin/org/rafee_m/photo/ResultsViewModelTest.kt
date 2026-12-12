package org.rafee_m.photo

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.AndroidFileOperations
import org.rafee_m.photo.core.data.DedupScanner
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.dedup.SimilarityLevel
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.DedupDependencies
import org.rafee_m.photo.feature.dedup.PhotoSort
import org.rafee_m.photo.feature.dedup.SetSort
import org.rafee_m.photo.feature.dedup.results.MarkState
import org.rafee_m.photo.feature.dedup.results.Results
import org.rafee_m.photo.feature.dedup.results.ResultsState
import org.rafee_m.photo.feature.dedup.results.ResultsViewModel
import org.robolectric.shadows.ShadowLooper

/** A session's results through the real scanner and engine, over [FakeDedupFiles] and the real database. */
@RunWith(AndroidJUnit4::class)
class ResultsViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val stores = openStores(context, inMemory = true)
    private val files = FakeDedupFiles()
    private val deps = DedupDependencies(
        stores.dedup,
        DedupScanner(files, stores.hashes),
        files,
        AndroidFileOperations(context),
    )
    private val config = MutableStateFlow(DedupConfig())
    private val photo = FakeDedupFiles.picture(seed = 1)

    private suspend fun session() = stores.dedup.create("Camera", listOf("/sd"), setOf(MediaType.PHOTO))

    private suspend fun open(id: Long) = ResultsViewModel(deps, id, config)

    /** Runs the main thread until the screen shows results. */
    private suspend fun ResultsViewModel.ready(): Results = withTimeout(TIMEOUT) {
        var found: Results? = null
        while (found == null) {
            ShadowLooper.idleMainLooper()
            found = (state.value as? ResultsState.Ready)?.results
            if (found == null) kotlinx.coroutines.delay(10)
        }
        found
    }

    private suspend fun ResultsViewModel.waitFor(check: (ResultsState) -> Boolean): ResultsState = withTimeout(
        TIMEOUT
    ) {
        while (!check(state.value)) {
            ShadowLooper.idleMainLooper()
            kotlinx.coroutines.delay(10)
        }
        state.value
    }

    /** The session's stored choices once no write is pending: unchanged for [QUIET_ROUNDS] looks in a row. */
    private suspend fun settledMarks(id: Long): Map<String, Boolean> = withTimeout(TIMEOUT) {
        var last = stores.dedup.marks(id)
        var quiet = 0
        while (quiet < QUIET_ROUNDS) {
            ShadowLooper.idleMainLooper()
            delay(10)
            val now = stores.dedup.marks(id)
            if (now == last) quiet++ else quiet = 0
            last = now
        }
        last
    }

    private fun library() {
        files.photo("/sd/DCIM/Camera/a.jpg", photo, content = "same bytes")
        files.photo("/sd/Download/a.jpg", photo, content = "same bytes")
        files.photo("/sd/DCIM/Camera/b.jpg", FakeDedupFiles.picture(seed = 2))
        files.photo("/sd/WhatsApp/b.jpg", FakeDedupFiles.shrunk(FakeDedupFiles.picture(seed = 2), 200))
        files.photo("/sd/DCIM/Camera/c.jpg", FakeDedupFiles.picture(seed = 3))
    }

    @Test
    fun openingScansAndShowsAnExactSetMarkedAndASimilarSetSuggested() = runBlocking {
        library()
        val results = open(session()).ready()

        assertEquals(mapOf(SetKind.EXACT to 1, SetKind.SIMILAR to 1), results.counts)
        val exact = results.sets.single { it.kind == SetKind.EXACT }
        assertEquals(listOf(MarkState.KEEP, MarkState.DELETE), exact.members.map { it.state })
        assertEquals("/sd/DCIM/Camera/a.jpg", exact.keeper.file.path)
        val similar = results.sets.single { it.kind == SetKind.SIMILAR }
        assertEquals(listOf(MarkState.KEEP, MarkState.SUGGESTED), similar.members.map { it.state })
        assertEquals(1, results.markedCount)
        assertEquals(1, results.openSuggestions)
        assertEquals(5, results.checked)
    }

    @Test
    fun aLevelChangeRegroupsWithoutReadingAFile() = runBlocking {
        library()
        val vm = open(session())
        vm.ready()
        val decodes = files.decodes
        val listings = files.listings

        vm.setLevel(SimilarityLevel.IDENTICAL)
        ShadowLooper.idleMainLooper()
        vm.setLevel(SimilarityLevel.LOOSE)
        // Regrouping runs off the main thread: wait for the new level's results, not the ones on screen.
        vm.waitFor { s -> (s as? ResultsState.Ready)?.results?.level == SimilarityLevel.LOOSE }

        assertEquals(decodes, files.decodes)
        assertEquals(listings, files.listings)
    }

    @Test
    fun theLastKeptPhotoCannotBeMarkedAndChoicesSurviveReopening() = runBlocking {
        library()
        val id = session()
        val vm = open(id)
        val similar = vm.ready().sets.single { it.kind == SetKind.SIMILAR }
        val (keeper, copy) = similar.members.map { it.file.path }

        vm.setKeep(copy, keep = false)
        vm.setKeep(keeper, keep = false) // refused: the last kept one
        val after = vm.ready().sets.single { it.kind == SetKind.SIMILAR }
        assertEquals(listOf(MarkState.KEEP, MarkState.DELETE), after.members.map { it.state })
        assertEquals(false, after.keeper.canDelete)

        // A refused choice is not stored either: it would act later, once the other photo is kept. Writes land
        // asynchronously but in call order: once a later choice (the barrier) is stored, every earlier one is.
        val barrier = vm.ready().sets.single { it.kind == SetKind.EXACT }.members.last().file.path
        vm.setKeep(barrier, keep = false)
        val stored = withTimeout(TIMEOUT) {
            var marks = stores.dedup.marks(id)
            while (barrier !in marks) {
                ShadowLooper.idleMainLooper()
                delay(10)
                marks = stores.dedup.marks(id)
            }
            marks
        }
        assertEquals(mapOf(copy to false, barrier to false), stored)
        val reopened = open(id).ready().sets.single { it.kind == SetKind.SIMILAR }
        assertEquals(listOf(MarkState.KEEP, MarkState.DELETE), reopened.members.map { it.state })
    }

    @Test
    fun markAllSuggestionsActsOnTheKindShown() = runBlocking {
        library()
        val vm = open(session())
        vm.ready()

        assertEquals(1, vm.ready().openSuggestions)
        vm.setFilter(SetKind.EXACT)
        // The bar counts what its button acts on: exact sets have no suggestions, so there is nothing to mark.
        assertEquals("no suggestion among the sets shown", 0, vm.ready().openSuggestions)
        vm.acceptAllSuggestions()
        assertEquals("the similar suggestion was not marked", 1, vm.ready().markedCount)

        vm.setFilter(null)
        vm.acceptAllSuggestions()
        val results = vm.ready()
        assertEquals(0, results.openSuggestions)
        assertEquals(2, results.markedCount)
    }

    @Test
    fun unmarkAllPutsTheMarkedSuggestionsShownBackAndKeepsExactCopiesMarked() = runBlocking {
        library()
        val id = session()
        val vm = open(id)
        assertEquals("nothing marked to unmark yet", 0, vm.ready().markedSuggestions)
        vm.acceptAllSuggestions()
        assertEquals(1, vm.ready().markedSuggestions)
        assertEquals(2, vm.ready().markedCount)

        // Like Mark all, it acts on the sets shown: exact sets have no suggestions.
        vm.setFilter(SetKind.EXACT)
        assertEquals(0, vm.ready().markedSuggestions)
        vm.unmarkAllSuggestions()
        assertEquals("the similar suggestion stays marked", 2, vm.ready().markedCount)

        vm.setFilter(null)
        vm.unmarkAllSuggestions()
        val results = vm.ready()
        assertEquals(1, results.openSuggestions)
        assertEquals(0, results.markedSuggestions)
        assertEquals("the exact copy stays marked", 1, results.markedCount)

        // The choice is cleared in the store too: reopened, the suggestion is open (dashed) again.
        val copy = results.sets.single { it.kind == SetKind.SIMILAR }.members.last().file.path
        withTimeout(TIMEOUT) {
            while (copy in stores.dedup.marks(id)) {
                ShadowLooper.idleMainLooper() // a write waits for the one before it, which finishes on the main thread
                delay(10)
            }
        }
        val reopened = open(id).ready().sets.single { it.kind == SetKind.SIMILAR }
        assertEquals(listOf(MarkState.KEEP, MarkState.SUGGESTED), reopened.members.map { it.state })
    }

    @Test
    fun choicesMadeFasterThanTheyAreStoredAreStoredInTheOrderMade() = runBlocking {
        library()
        val id = session()
        val vm = open(id)
        val copy = vm.ready().sets.single { it.kind == SetKind.SIMILAR }.members.last().file.path

        // Mark all and Unmark all, tapped faster than the database writes: the last tap (Mark all) must win.
        repeat(QUICK_TAPS) {
            vm.acceptAllSuggestions()
            vm.unmarkAllSuggestions()
        }
        vm.acceptAllSuggestions()
        assertEquals(1, vm.ready().markedSuggestions)

        assertEquals("the stored choice is the last one made", false, settledMarks(id)[copy])
        val reopened = open(id).ready().sets.single { it.kind == SetKind.SIMILAR }
        assertEquals(listOf(MarkState.KEEP, MarkState.DELETE), reopened.members.map { it.state })
    }

    @Test
    fun stopKeepsTheScreenStoppedAndContinueFinishes() = runBlocking {
        library()
        files.gate = CompletableDeferred()
        val vm = open(session())
        vm.waitFor { it is ResultsState.Scanning }

        vm.stop()
        vm.waitFor { it == ResultsState.Stopped }
        files.gate = null
        vm.rescan()

        assertEquals(1, vm.ready().counts[SetKind.EXACT])
    }

    @Test
    fun onlyAChangeOfWhatIsSearchedScansAgain() = runBlocking {
        library()
        val vm = open(session())
        vm.ready()
        val listings = files.listings

        config.value = config.value.copy(markExactCopies = false, sortSets = SetSort.SIZE)
        val regrouped = vm.waitFor { s -> (s as? ResultsState.Ready)?.results?.markedCount == 0 }
        assertEquals(listings, files.listings)
        assertTrue(regrouped is ResultsState.Ready)

        config.value = config.value.copy(findSimilar = false)
        vm.waitFor { s -> (s as? ResultsState.Ready)?.results?.counts?.containsKey(SetKind.SIMILAR) == false }
        assertEquals(listings + 1, files.listings)
    }

    @Test
    fun whereToLookScansAgainAndTheSmallestSizeLeavesSmallerFilesOut() = runBlocking {
        library() // the exact pair is 10 bytes each, the similar pair 24 and 27
        val vm = open(session())
        assertEquals(setOf(SetKind.EXACT, SetKind.SIMILAR), vm.ready().counts.keys)
        val listings = files.listings

        config.value = config.value.copy(includeHidden = false)
        vm.waitFor { files.listings == listings + 1 && it is ResultsState.Ready }

        config.value = config.value.copy(minSizeBytes = 20)
        val ready = vm.waitFor { s -> (s as? ResultsState.Ready)?.results?.counts?.containsKey(SetKind.EXACT) == false }
        assertEquals(listings + 2, files.listings)
        assertEquals(setOf(SetKind.SIMILAR), (ready as ResultsState.Ready).results.counts.keys)
    }

    @Test
    fun theOrderInASetFollowsTheSettingWithTheKeeperFirst() = runBlocking {
        files.photo("/sd/DCIM/Camera/x.jpg", photo, content = "x", taken = 2_000L)
        files.photo("/sd/A/x.jpg", photo, content = "x", taken = 1_000L)
        files.photo("/sd/B/x.jpg", photo, content = "x", taken = 3_000L)
        config.value = config.value.copy(sortInSet = PhotoSort.NEWEST)
        val vm = open(session())
        val paths = { r: Results -> r.sets.single().members.map { it.file.path } }
        assertEquals(listOf("/sd/DCIM/Camera/x.jpg", "/sd/B/x.jpg", "/sd/A/x.jpg"), paths(vm.ready()))

        config.value = config.value.copy(sortInSet = PhotoSort.OLDEST)
        val oldest = vm.waitFor { s -> (s as? ResultsState.Ready)?.results?.let(paths)?.get(1) == "/sd/A/x.jpg" }
        val oldestOrder = paths((oldest as ResultsState.Ready).results)
        assertEquals(listOf("/sd/DCIM/Camera/x.jpg", "/sd/A/x.jpg", "/sd/B/x.jpg"), oldestOrder)
    }

    @Test
    fun leavingPausesAScanAndComingBackContinuesIt() = runBlocking {
        library()
        val gate = CompletableDeferred<Unit>()
        files.gate = gate
        val vm = open(session())
        vm.waitFor { it is ResultsState.Scanning && files.decodes > 0 }

        vm.pause()
        vm.waitFor { it is ResultsState.Stopped }
        gate.complete(Unit)
        val listings = files.listings

        vm.resume()
        assertEquals(setOf(SetKind.EXACT, SetKind.SIMILAR), vm.ready().counts.keys)
        assertEquals(listings + 1, files.listings)
        vm.resume() // nothing was paused: nothing runs again
        ShadowLooper.idleMainLooper()
        assertEquals(listings + 1, files.listings)
    }

    @Test
    fun aStoppedScanIsNotReplacedByTheLastResultsWhenAnOptionChanges() = runBlocking {
        library()
        val vm = open(session())
        vm.ready()
        files.gate = CompletableDeferred()
        vm.rescan()
        vm.waitFor { it is ResultsState.Scanning }
        vm.stop()
        vm.waitFor { it is ResultsState.Stopped }

        config.value = config.value.copy(markExactCopies = false) // regroups only
        ShadowLooper.idleMainLooper()
        delay(200)
        ShadowLooper.idleMainLooper()

        assertEquals(ResultsState.Stopped, vm.state.value)
    }

    @Test
    fun notDuplicatesRemovesTheSetForGood() = runBlocking {
        library()
        val vm = open(session())
        val similar = vm.ready().sets.single { it.kind == SetKind.SIMILAR }

        vm.dismiss(similar.key)
        vm.waitFor { s -> (s as? ResultsState.Ready)?.results?.counts?.get(SetKind.SIMILAR) == null }

        withTimeout(TIMEOUT) { // the write lands asynchronously
            while (stores.dedup.dismissed().isEmpty()) {
                ShadowLooper.idleMainLooper()
                delay(10)
            }
        }
        assertEquals(null, open(session()).ready().counts[SetKind.SIMILAR])
    }

    @Test
    fun aHiddenOriginalIsKeptOverASmallerCopyAlsoFromTheSavedResults() = runBlocking {
        // Found only by the hidden-folder walk, so listed as 0 × 0; the decode reads 4032 × 3024 from its header.
        val original = "/sd/Backup/IMG_1.jpg"
        files.photo(original, photo, listed = 0 to 0, fullSize = 4032 to 3024)
        files.photo("/sd/Pictures/IMG_1_small.jpg", FakeDedupFiles.shrunk(photo, 200), listed = 1600 to 1200)
        val id = session()

        val first = open(id).ready().sets.single()
        files.decodes = 0
        val again = open(id).ready().sets.single() // a second scan: everything from the saved results

        assertEquals(0, files.decodes)
        for (set in listOf(first, again)) {
            assertEquals(SetKind.SIMILAR, set.kind)
            assertEquals(original, set.keeper.file.path)
            assertEquals(4032 to 3024, set.keeper.file.width to set.keeper.file.height)
        }
    }

    @Test
    fun aFilterWhoseSetsAreGoneShowsEveryKindAgain() = runBlocking {
        library()
        val vm = open(session())
        vm.setFilter(SetKind.SIMILAR)
        val similar = vm.ready().sets.single()

        vm.dismiss(similar.key)
        val results = (
            vm.waitFor { s -> (s as? ResultsState.Ready)?.results?.counts?.get(SetKind.SIMILAR) == null }
                as ResultsState.Ready
            ).results

        // Not an empty list under a chip that no longer exists (and no bar): every remaining set, unfiltered.
        assertEquals(null, results.filter)
        assertEquals(listOf(SetKind.EXACT), results.sets.map { it.kind })
    }

    @Test
    fun theSessionListGetsTheScansSummary() = runBlocking {
        library()
        val id = session()
        open(id).ready()

        val info = withTimeout(TIMEOUT) {
            stores.dedup.sessions.first { list -> list.single().scannedAt != null }.single()
        }
        assertEquals(2, info.setCount)
        assertTrue(info.freeableBytes > 0)
    }

    @Test
    fun aMissingSessionAndARefusedListingAreShown() = runBlocking {
        assertEquals(ResultsState.Missing, open(999).waitFor { it == ResultsState.Missing })

        files.failListing = true
        assertEquals(ResultsState.Failed, open(session()).waitFor { it == ResultsState.Failed })
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val QUICK_TAPS = 20
        const val QUIET_ROUNDS = 50
    }
}
