package org.rafee_m.photo.core.dedup

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DedupEngineTest {
    private val t0 = 1_700_000_000_000L
    private val photo = TestImages.scene(seed = 21)

    private suspend fun scan(library: Library, options: AnalysisOptions = AnalysisOptions()) =
        Grouping.group(DedupEngine.analyze(library.files, library.reader(), options), GroupingOptions())

    private fun List<DuplicateSet>.paths() = map { set -> set.kind to set.members.map { it.file.path } }

    @Test
    fun byteIdenticalCopiesFormAnExactSetKeepingTheCameraCopy() = runTest {
        val library = Library().apply {
            photo("/WhatsApp/a.jpg", photo, content = "same")
            photo("/DCIM/Camera/a.jpg", photo, content = "same")
            photo("/DCIM/Camera/other.jpg", TestImages.scene(seed = 22))
        }

        val sets = scan(library)

        assertEquals(listOf(SetKind.EXACT to listOf("/DCIM/Camera/a.jpg", "/WhatsApp/a.jpg")), sets.paths())
        assertEquals(MemberRole.COPY, sets[0].members[1].role)
    }

    @Test
    fun copiesAreDecodedOnceForTheirFingerprint() = runTest {
        val library = Library().apply {
            photo("/a/1.jpg", photo, content = "same")
            photo("/b/1.jpg", photo, content = "same")
        }
        val reader = library.reader()

        DedupEngine.analyze(library.files, reader)

        assertEquals(1, reader.fingerprintsMade)
    }

    @Test
    fun aMessengerCopyIsSimilarAndTheOriginalIsKept() = runTest {
        val library = Library().apply {
            photo("/DCIM/Camera/IMG_1.jpg", photo, dateTaken = t0)
            photo("/WhatsApp/Sent/IMG-1.jpg", TestImages.shrunk(photo, 200), width = 1600, height = 1200)
            photo("/DCIM/Camera/IMG_2.jpg", TestImages.scene(seed = 99), dateTaken = t0 + 3_600_000)
        }

        val sets = scan(library)

        assertEquals(
            listOf(SetKind.SIMILAR to listOf("/DCIM/Camera/IMG_1.jpg", "/WhatsApp/Sent/IMG-1.jpg")),
            sets.paths()
        )
        assertEquals(MemberRole.OTHER, sets[0].members[1].role)
    }

    @Test
    fun exactCopiesOfASimilarPhotoJoinItsSetSoEveryPhotoIsInOneSet() = runTest {
        val small = TestImages.shrunk(photo, 200)
        val library = Library().apply {
            photo("/DCIM/Camera/IMG_1.jpg", photo)
            photo("/WhatsApp/Sent/a.jpg", small, content = "small copy", width = 1600, height = 1200)
            photo("/Download/a.jpg", small, content = "small copy", width = 1600, height = 1200)
        }

        val sets = scan(library)

        assertEquals(1, sets.size)
        assertEquals(SetKind.SIMILAR, sets[0].kind)
        assertEquals(3, sets[0].members.size)
        val copy = sets[0].members.single { it.sameAs != null }
        assertEquals(MemberRole.OTHER, copy.role)
    }

    @Test
    fun nearBlankPhotosAreNeverMatched() = runTest {
        val library = Library().apply {
            photo("/DCIM/1.jpg", TestImages.blank(tone = 30, seed = 1))
            photo("/DCIM/2.jpg", TestImages.blank(tone = 31, seed = 2))
        }

        assertEquals(emptyList(), scan(library))
    }

    @Test
    fun aPhotoTakenASecondApartFromAnotherAngleIsTheSameScene() = runTest {
        val library = Library().apply {
            photo("/DCIM/Camera/1.jpg", photo, dateTaken = t0)
            photo("/DCIM/Camera/2.jpg", TestImages.moved(photo, 6.0, 1.08, 40.0, -20.0), dateTaken = t0 + 20_000)
        }

        val sets = scan(library)

        assertEquals(listOf(SetKind.SCENE), sets.map { it.kind })
    }

    @Test
    fun aPairWhoseKeypointsCouldNotBeReadIsJudgedAgainNextTime() = runTest {
        val library = Library().apply {
            photo("/DCIM/Camera/1.jpg", photo, dateTaken = t0)
            photo("/DCIM/Camera/2.jpg", TestImages.moved(photo, 3.0, 1.0, 100.0, 0.0), dateTaken = t0 + 40_000)
        }
        val reader = library.reader()
        reader.noFeatures += "/DCIM/Camera/2.jpg"

        assertEquals(emptyList(), Grouping.group(DedupEngine.analyze(library.files, reader), GroupingOptions()))
        assertEquals(emptyMap(), reader.verdicts, "no verdict remembered from a failed read")

        reader.noFeatures.clear()
        val sets = Grouping.group(DedupEngine.analyze(library.files, reader), GroupingOptions())
        assertEquals(listOf(SetKind.SCENE), sets.map { it.kind })
    }

    @Test
    fun aStepAsideIsConfirmedByOrbAlthoughItsHashIsFar() = runTest {
        val moved = TestImages.moved(photo, 3.0, 1.0, 100.0, 0.0) // hashes 32 bits apart, 46 keypoints agree
        val library = Library().apply {
            photo("/DCIM/Camera/1.jpg", photo, dateTaken = t0)
            photo("/DCIM/Camera/2.jpg", moved, dateTaken = t0 + 40_000)
        }
        val reader = library.reader()

        val sets = Grouping.group(DedupEngine.analyze(library.files, reader), GroupingOptions())

        assertEquals(listOf(SetKind.SCENE), sets.map { it.kind })
        assertTrue(reader.verdicts.values.single() >= DedupParameters.ORB_MIN_INLIERS)
    }

    @Test
    fun screenshotsTakenInARowAreNeverTheSameScene() = runTest {
        val library = Library().apply {
            photo("/Pictures/Screenshots/Screenshot_1.png", photo, dateTaken = t0)
            photo(
                "/Pictures/Screenshots/Screenshot_2.png",
                TestImages.moved(photo, 0.0, 1.0, 0.0, 8.0),
                dateTaken = t0 + 2_000
            )
        }

        assertEquals(emptyList(), scan(library).filter { it.kind == SetKind.SCENE })
    }

    @Test
    fun aLowTextureBurstCountsOnlyWhenOrbCannotJudgeAndTheShotsAreSecondsApart() = runTest {
        // Blurred and flat: no keypoints, hashes 16 bits apart (beyond the scene radius, within the burst radius).
        val smooth = TestImages.adjusted(TestImages.blurred(photo, radius = 6), 0.4f, 60f)
        val shifted = TestImages.adjusted(
            TestImages.blurred(TestImages.moved(photo, 1.0, 1.0, 30.0, 0.0), 6),
            0.4f,
            60f
        )
        fun library(gap: Long) = Library().apply {
            photo("/DCIM/Camera/1.jpg", smooth, dateTaken = t0)
            photo("/DCIM/Camera/2.jpg", shifted, dateTaken = t0 + gap)
        }
        val reader = library(1_000).reader()
        val analysis = DedupEngine.analyze(library(1_000).files, reader)
        val d = PerceptualHash.distance(analysis.fingerprints[0]!!.hash, analysis.fingerprints[1]!!.hash)
        assertTrue(d > DedupParameters.SCENE_HASH_RADIUS && d <= DedupParameters.BURST_RADIUS, "set-up: d = $d")

        assertEquals(DedupParameters.VERDICT_UNJUDGED, reader.verdicts.values.single())
        assertEquals(listOf(SetKind.SCENE), Grouping.group(analysis, GroupingOptions()).map { it.kind })
        assertEquals(emptyList(), scan(library(10_000)).filter { it.kind == SetKind.SCENE }, "10 s apart: no burst")
    }

    @Test
    fun theSameSceneNeedsTheSameFolderAndTheTimeSpan() = runTest {
        val moved = TestImages.moved(photo, 6.0, 1.08, 40.0, -20.0)
        val otherFolder = Library().apply {
            photo("/DCIM/Camera/1.jpg", photo, dateTaken = t0)
            photo("/Pictures/2.jpg", moved, dateTaken = t0 + 20_000)
        }
        val minutesLater = Library().apply {
            photo("/DCIM/Camera/1.jpg", photo, dateTaken = t0)
            photo("/DCIM/Camera/2.jpg", moved, dateTaken = t0 + 5 * 60_000)
        }
        val noDate = Library().apply {
            photo("/DCIM/Camera/1.jpg", photo)
            photo("/DCIM/Camera/2.jpg", moved)
        }

        assertEquals(emptyList(), scan(otherFolder).filter { it.kind == SetKind.SCENE })
        assertEquals(emptyList(), scan(minutesLater).filter { it.kind == SetKind.SCENE })
        assertEquals(
            emptyList(),
            scan(noDate).filter { it.kind == SetKind.SCENE },
            "copied files share no capture time"
        )
    }

    @Test
    fun unrelatedPhotosTakenSecondsApartAreNotTheSameScene() = runTest {
        val library = Library().apply {
            for (i in 0 until 6) {
                val scene = TestImages.scene(seed = 300 + i)
                photo("/DCIM/Camera/$i.jpg", scene, dateTaken = t0 + i * 1_000L)
            }
        }

        assertEquals(emptyList(), scan(library))
    }

    @Test
    fun aHiddenOriginalWhoseSizeTheListingDidNotKnowIsKeptOverASmallerCopy() = runTest {
        // Found only by the hidden-folder walk: no index entry, so the listing says 0 × 0. The decode reads the full
        // size from the header, and "More pixels" must judge by it, not by the 0.
        val library = Library().apply {
            photo("/Backup/IMG_1.jpg", photo, width = 0, height = 0, fullSize = 4032 to 3024)
            photo("/Pictures/IMG_1_small.jpg", TestImages.shrunk(photo, 200), width = 1600, height = 1200)
        }
        val analysis = DedupEngine.analyze(library.files, library.reader())

        val set = Grouping.group(analysis, GroupingOptions()).single()

        assertEquals(SetKind.SIMILAR, set.kind)
        assertEquals("/Backup/IMG_1.jpg", set.keeper.file.path)
        assertEquals(4032 to 3024, set.keeper.file.width to set.keeper.file.height, "shown with its real size")
        val copy = analysis.files.single { it.path == "/Pictures/IMG_1_small.jpg" }
        assertEquals(1600 to 1200, copy.width to copy.height, "a size the listing knew stays as it was")
    }

    /**
     * Identical bytes have identical pixels: a copy listed without a size (a hidden folder, a video not indexed yet)
     * must not lose the camera-folder preference to one listed with it. Nothing is decoded here to learn the size.
     */
    @Test
    fun ofIdenticalCopiesTheCameraFoldersIsKeptAlsoWhenItsSizeIsUnknown() = runTest {
        val library = Library().apply {
            photo("/Download/a.jpg", photo, content = "same")
            photo("/DCIM/Camera/a.jpg", photo, content = "same", width = 0, height = 0)
        }
        val exactOnly = AnalysisOptions(similar = false, edited = false, scene = false)

        val set = Grouping.group(DedupEngine.analyze(library.files, library.reader(), exactOnly), GroupingOptions())
            .single()

        assertEquals("/DCIM/Camera/a.jpg", set.keeper.file.path)
        assertEquals(library.files.first().pixels, set.keeper.file.pixels)
    }

    @Test
    fun eachPhotosKeypointsAreReadOnceWhateverTheListingOrder() = runTest {
        // A camera folder listed out of time order (a restored backup): the same-scene pairs are still judged in time
        // order, so the keypoints of the few photos around each one stay at hand and no photo is decoded twice.
        val count = 60
        val library = Library().apply {
            for (k in 0 until count) {
                val i = k * 37 % count // 37 and 60 share no factor: every photo once, scrambled
                photo("/DCIM/Camera/$i.jpg", TestImages.scene(seed = 400 + i), dateTaken = t0 + i * 1_000L)
            }
        }
        val reader = library.reader()

        DedupEngine.analyze(library.files, reader, AnalysisOptions(similar = false, edited = false))

        assertEquals(count, reader.featuresMade)
    }

    @Test
    fun orbVerdictsAreStoredAndNotComputedAgain() = runTest {
        val library = Library().apply {
            photo("/DCIM/Camera/1.jpg", photo, dateTaken = t0)
            photo("/DCIM/Camera/2.jpg", TestImages.moved(photo, 8.0, 1.12, 60.0, 30.0), dateTaken = t0 + 30_000)
        }
        val reader = library.reader()
        DedupEngine.analyze(library.files, reader)
        val first = reader.featuresMade
        assertTrue(first > 0, "the pair needed ORB (its hashes are 22 bits apart)")

        DedupEngine.analyze(library.files, reader)

        assertEquals(first, reader.featuresMade, "second scan read no keypoints")
    }

    @Test
    fun anEditedCopyInAnotherFolderIsFoundByItsCaptureTime() = runTest {
        val large = TestImages.scene(seed = 23, width = 1024, height = 768)
        val library = Library().apply {
            photo("/DCIM/Camera/IMG_5.jpg", large.scaledToFit(512), dateTaken = t0 + 123)
            photo(
                "/Pictures/Snapseed/IMG_5.jpg",
                TestImages.cropped(large, 0.8f).scaledToFit(512),
                dateTaken = t0 + 123
            )
        }

        val sets = scan(library)

        assertEquals(listOf(SetKind.SIMILAR), sets.map { it.kind })
        assertTrue(sets[0].members[1].editedCopy)
    }

    @Test
    fun manyFilesSharingOneCaptureTimeAreNoEditHistoryAndCostNoKeypoints() = runTest {
        // An import stamped one time on a batch: as edited copies they would be compared all against all.
        val library = Library().apply {
            repeat(12) { i ->
                val folder = if (i % 2 == 0) "/Import/A" else "/Import/B"
                photo("$folder/$i.jpg", TestImages.scene(seed = 100 + i), dateTaken = t0 + 123)
            }
        }
        val reader = library.reader()

        DedupEngine.analyze(library.files, reader, AnalysisOptions(similar = false, scene = false))

        assertEquals(0, reader.featuresMade)
    }

    @Test
    fun twoShotsOfOneSecondInOneFolderAreTheSameSceneNotEditedCopies() = runTest {
        // Whole-second capture times are shared by a burst's shots; 22 bits apart is within the edited radius.
        val library = Library().apply {
            photo("/DCIM/Camera/1.jpg", photo, dateTaken = t0)
            photo("/DCIM/Camera/2.jpg", TestImages.moved(photo, 8.0, 1.12, 60.0, 30.0), dateTaken = t0)
        }

        val sets = scan(library)

        assertEquals(listOf(SetKind.SCENE), sets.map { it.kind })
        assertTrue(sets.single().members.none { it.editedCopy })
    }

    @Test
    fun aMirroredCopyIsFoundOnlyWithTurnedCopiesOn() = runTest {
        val square = TestImages.scene(seed = 24, width = 384, height = 384)
        val library = Library().apply {
            photo("/DCIM/a.jpg", square)
            photo("/DCIM/b.jpg", TestImages.mirrored(square))
        }

        assertEquals(emptyList(), scan(library))
        assertEquals(listOf(SetKind.SIMILAR), scan(library, AnalysisOptions(rotations = true)).map { it.kind })
    }

    @Test
    fun videosAreComparedByContentOnlyAndNeverDecoded() = runTest {
        val library = Library().apply {
            video("/DCIM/Camera/v.mp4", "video bytes")
            video("/Telegram/v.mp4", "video bytes")
        }
        val reader = library.reader()

        val sets = Grouping.group(DedupEngine.analyze(library.files, reader), GroupingOptions())

        assertEquals(listOf(SetKind.EXACT), sets.map { it.kind })
        assertEquals(0, reader.fingerprintsMade)
    }

    @Test
    fun aPhotoThatCannotBeDecodedIsReportedAndLeftOut() = runTest {
        val library = Library().apply { photo("/DCIM/ok.jpg", photo) }
        val broken = MediaFile("/DCIM/broken.jpg", 10, t0, null, 0, 0)

        val analysis = DedupEngine.analyze(library.files + broken, library.reader())

        assertEquals(listOf(broken), analysis.unreadable)
    }

    @Test
    fun withOnlyExactCopiesWantedNoPhotoIsDecoded() = runTest {
        val library = Library().apply {
            photo("/a.jpg", photo)
            photo("/b.jpg", TestImages.shrunk(photo, 200))
        }
        val reader = library.reader()

        DedupEngine.analyze(library.files, reader, AnalysisOptions(similar = false, edited = false, scene = false))

        assertEquals(0, reader.fingerprintsMade)
    }

    @Test
    fun progressReachesTheEndOfEachPhase() = runTest {
        val library = Library().apply {
            photo("/DCIM/Camera/1.jpg", photo, content = "same", dateTaken = t0)
            photo("/DCIM/Camera/2.jpg", photo, content = "same", dateTaken = t0)
            photo("/DCIM/Camera/3.jpg", TestImages.scene(seed = 25), dateTaken = t0 + 1_000)
        }
        val last = HashMap<ScanPhase, Pair<Int, Int>>()

        DedupEngine.analyze(library.files, library.reader()) { phase, done, total -> last[phase] = done to total }

        last.forEach { (phase, value) -> assertEquals(value.second, value.first, "$phase") }
        assertTrue(ScanPhase.FINGERPRINTS in last)
    }
}
