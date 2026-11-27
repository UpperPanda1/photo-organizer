package org.rafee_m.photo.core.dedup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GroupingTest {
    /** An analysis of single-file units with the given hashes and similar pairs (exact distances). */
    private fun analysis(
        files: List<MediaFile>,
        similar: List<Triple<Int, Int, Int>> = emptyList(),
        scene: List<Triple<Int, Int, Int>> = emptyList(),
        units: List<IntArray> = files.indices.map { intArrayOf(it) },
        hash: (Int) -> Long = { it.toLong() },
        shape: (Int) -> Pair<Int, Int> = { 400 to 300 },
    ) = DedupAnalysis(
        files = files,
        units = units,
        fingerprints = units.indices.map {
            Fingerprint(hash(it), null, 1_000.0, 50.0, shape(it).first, shape(it).second)
        },
        pairs = FoundPairs(similar = pairs(similar), scene = pairs(scene)),
        rotations = false,
        unreadable = emptyList(),
    )

    private fun pairs(list: List<Triple<Int, Int, Int>>) = PairList().apply {
        list.forEach { (a, b, d) ->
            add(
                a,
                b,
                d
            )
        }
    }

    private fun List<DuplicateSet>.paths() = map { set -> set.members.map { it.file.path } }

    private val a = file("/DCIM/Camera/a.jpg", width = 4000, height = 3000)
    private val b = file("/WhatsApp/b.jpg", width = 1600, height = 1200)

    @Test
    fun aDeletedCentreDoesNotLeaveTwoUnrelatedPhotosInOneSet() {
        // b and c are each like a, not like each other: once a is deleted they are no set.
        val c = file("/Download/c.jpg", width = 1600, height = 1200)
        val analysis = analysis(listOf(a, b, c), similar = listOf(Triple(0, 1, 2), Triple(0, 2, 3)))
        assertEquals(
            setOf(a.path, b.path, c.path),
            Grouping.group(analysis, GroupingOptions()).paths().single().toSet()
        )

        assertEquals(emptyList(), Grouping.group(analysis, GroupingOptions(excluded = setOf(a.path))))
    }

    @Test
    fun anExactGroupLeftWithOneFileIsNoSetAndOneLeftWithTwoKeepsItsRoles() {
        val copy = file("/Download/a.jpg", width = 4000, height = 3000)
        val other = file("/WhatsApp/a.jpg", width = 4000, height = 3000)
        val analysis = analysis(listOf(a, copy, other), units = listOf(intArrayOf(0, 1, 2)))

        val left = Grouping.group(analysis, GroupingOptions(excluded = setOf(a.path))).single()
        assertEquals(listOf(MemberRole.KEEPER, MemberRole.COPY), left.members.map { it.role })
        assertEquals(setOf(copy.path, other.path), left.members.map { it.file.path }.toSet())
        assertEquals(emptyList(), Grouping.group(analysis, GroupingOptions(excluded = setOf(a.path, copy.path))))
    }

    @Test
    fun theLevelDecidesWhichPairsFormSets() {
        val analysis = analysis(listOf(a, b), similar = listOf(Triple(0, 1, 10)))

        assertEquals(emptyList(), Grouping.group(analysis, GroupingOptions(level = SimilarityLevel.CLOSE)))
        assertEquals(
            listOf(listOf(a.path, b.path)),
            Grouping.group(analysis, GroupingOptions(level = SimilarityLevel.SIMILAR)).paths()
        )
    }

    @Test
    fun screenshotsAreStrictByDefaultAndCanBeLeftOut() {
        val s1 = file("/Pictures/Screenshots/Screenshot_1.png", width = 1080, height = 2400)
        val s2 = file("/Pictures/Screenshots/Screenshot_2.png", width = 1080, height = 2400)
        val near = analysis(listOf(s1, s2), similar = listOf(Triple(0, 1, 3)))
        val further = analysis(listOf(s1, s2), similar = listOf(Triple(0, 1, 7)))

        assertEquals(1, Grouping.group(near, GroupingOptions()).size)
        assertEquals(0, Grouping.group(further, GroupingOptions()).size, "strict: 7 > 4")
        assertEquals(1, Grouping.group(further, GroupingOptions(screenshots = ScreenshotRule.NORMAL)).size)
        assertEquals(0, Grouping.group(near, GroupingOptions(screenshots = ScreenshotRule.SKIP)).size)
    }

    @Test
    fun photosOfAnotherShapeAreNotSimilarByHash() {
        val square = file("/DCIM/sq.jpg", width = 3000, height = 3000)
        val similar = listOf(Triple(0, 1, 2))
        val shapes = analysis(listOf(a, square), similar) { if (it == 1) 300 to 300 else 400 to 300 }

        assertEquals(emptyList(), Grouping.group(shapes, GroupingOptions()))
    }

    @Test
    fun theShapeComesFromTheDecodeSoAnUnturnedListingDoesNotHideAPortraitCopy() {
        // The listing reports the original's stored (landscape) size; both decode as portrait.
        val original = file("/DCIM/Camera/p.jpg", width = 4000, height = 3000)
        val copy = file("/WhatsApp/p.jpg", width = 1200, height = 1600)
        val portrait = DedupAnalysis(
            listOf(original, copy),
            listOf(intArrayOf(0), intArrayOf(1)),
            List(2) { Fingerprint(it.toLong(), null, 1_000.0, 50.0, 375, 500) },
            FoundPairs(similar = pairs(listOf(Triple(0, 1, 2)))),
            false,
            emptyList(),
        )

        assertEquals(1, Grouping.group(portrait, GroupingOptions()).size)
    }

    @Test
    fun dismissedPairsNeverFormASet() {
        val analysis = analysis(listOf(a, b), similar = listOf(Triple(0, 1, 2)))
        val dismissed = setOf(DismissedPair.of(b.sizeBytes, 1L, a.sizeBytes, 0L))

        assertEquals(emptyList(), Grouping.group(analysis, GroupingOptions(dismissed = dismissed)))
    }

    @Test
    fun theKeeperFollowsThePolicy() {
        val sharpSmall = file("/x/sharp.jpg", width = 3000, height = 2250)
        val files = listOf(a, sharpSmall)
        val analysis = DedupAnalysis(
            files,
            listOf(intArrayOf(0), intArrayOf(1)),
            listOf(Fingerprint(0, null, 1_000.0, 10.0, 400, 300), Fingerprint(1, null, 1_000.0, 90.0, 400, 300)),
            FoundPairs(similar = pairs(listOf(Triple(0, 1, 2)))),
            false,
            emptyList(),
        )
        val noFolder = KeeperPolicy(preferCameraFolder = false)

        assertEquals(a.path, Grouping.group(analysis, GroupingOptions(keeper = noFolder)).single().keeper.file.path)
        val sharper = noFolder.copy(first = KeeperRule.SHARPER)
        assertEquals(
            sharpSmall.path,
            Grouping.group(analysis, GroupingOptions(keeper = sharper)).single().keeper.file.path
        )
    }

    @Test
    fun anExactGroupInASimilarSetKeepsItsCopiesMarkedAsCopies() {
        val copy = file("/Download/a.jpg", width = 4000, height = 3000)
        val files = listOf(a, copy, b)
        val analysis = analysis(
            files,
            similar = listOf(Triple(0, 1, 3)),
            units = listOf(intArrayOf(0, 1), intArrayOf(2))
        )

        val set = Grouping.group(analysis, GroupingOptions()).single()

        assertEquals(listOf(MemberRole.KEEPER, MemberRole.COPY, MemberRole.OTHER), set.members.map { it.role })
        assertEquals(SetKind.SIMILAR, set.kind)
    }

    @Test
    fun aPhotoInASimilarSetIsNotAlsoInASceneSet() {
        val c = file("/DCIM/Camera/c.jpg", dateTaken = 5)
        val analysis = analysis(listOf(a, b, c), similar = listOf(Triple(0, 1, 2)), scene = listOf(Triple(0, 2, 14)))

        val sets = Grouping.group(analysis, GroupingOptions())

        val all = sets.flatMap { set -> set.members.map { it.file.path } }
        assertEquals(all.size, all.toSet().size)
        assertEquals(listOf(SetKind.SIMILAR), sets.map { it.kind })
    }

    @Test
    fun turningAKindOffRemovesItsSetsOnly() {
        val c = file("/DCIM/Camera/c.jpg")
        val d = file("/DCIM/Camera/d.jpg")
        val analysis = analysis(listOf(a, b, c, d), similar = listOf(Triple(0, 1, 2)), scene = listOf(Triple(2, 3, 14)))

        assertEquals(
            listOf(SetKind.SIMILAR, SetKind.SCENE),
            Grouping.group(analysis, GroupingOptions()).map { it.kind }
        )
        assertEquals(listOf(SetKind.SCENE), Grouping.group(analysis, GroupingOptions(similar = false)).map { it.kind })
        assertEquals(listOf(SetKind.SIMILAR), Grouping.group(analysis, GroupingOptions(scene = false)).map { it.kind })
    }

    @Test
    fun everyMemberCarriesItsDistanceToTheKeeper() {
        val set = Grouping.group(analysis(listOf(a, b), similar = listOf(Triple(0, 1, 5))), GroupingOptions()).single()
        assertEquals(listOf(0, 5), set.members.map { it.distance })
        assertTrue(set.hashes.keys.containsAll(listOf(a.path, b.path)))
    }
}
