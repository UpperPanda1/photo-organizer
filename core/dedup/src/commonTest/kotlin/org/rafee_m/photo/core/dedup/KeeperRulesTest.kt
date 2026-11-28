package org.rafee_m.photo.core.dedup

import kotlin.math.pow
import kotlin.math.sign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KeeperRulesTest {
    /**
     * A sort may throw ("Comparison method violates its general contract") when an order is not consistent, so every
     * order is checked on all triples: photos of one size with sharpness 1 % apart (inside a 2 % tie of each
     * neighbour), mixed formats, sizes and dates, and unknown sharpness.
     */
    @Test
    fun everyOrderIsConsistentSoSortingCannotFail() {
        val candidates = List(36) { i ->
            val format = listOf("jpg", "png", "heic")[i % 3]
            val path = "/d/${i.toString().padStart(2, '0')}.$format"
            val sharpness = if (i % 11 == 10) null else 100.0 * 1.01.pow(i / 2)
            val size = 3_000_000L + (i * 7_919 % 13) * 10_000
            Candidate(file(path, size = size, dateTaken = (i % 4) * 1_000L), sharpness)
        }
        assertConsistent("quality", KeeperRules.quality, candidates)
        KeeperRule.entries.forEach { rule ->
            assertConsistent(rule.name, KeeperRules.comparator(KeeperPolicy(first = rule)), candidates)
        }
    }

    /** Symmetric, and a ≤ b ≤ c gives a ≤ c, on every triple. */
    private fun assertConsistent(name: String, order: Comparator<Candidate>, candidates: List<Candidate>) {
        for (a in candidates) for (b in candidates) {
            val ab = order.compare(a, b).sign
            assertEquals(-ab, order.compare(b, a).sign, "$name: ${a.file.path} vs ${b.file.path} not symmetric")
            if (ab > 0) continue
            candidates.filter { order.compare(b, it) <= 0 }.forEach { c ->
                assertTrue(order.compare(a, c) <= 0, "$name: ${a.file.path} ≤ ${b.file.path} ≤ ${c.file.path}")
            }
        }
    }

    private fun best(policy: KeeperPolicy, vararg candidates: Candidate) =
        candidates.sortedWith(KeeperRules.comparator(policy)).first().file.path

    private val original = Candidate(file("/DCIM/Camera/a.jpg", size = 3_000_000, dateTaken = 1_000), 50.0)
    private val whatsApp = Candidate(file("/WhatsApp/Sent/a.jpg", size = 300_000, width = 1600, height = 1200), 49.0)

    @Test
    fun theCameraFolderComesFirstWhenPreferred() {
        val bigDownload = Candidate(file("/Download/a.jpg", size = 9_000_000, width = 8000, height = 6000), 50.0)

        assertEquals("/DCIM/Camera/a.jpg", best(KeeperPolicy(), original, bigDownload))
        assertEquals("/Download/a.jpg", best(KeeperPolicy(preferCameraFolder = false), original, bigDownload))
    }

    @Test
    fun morepixelsBeatAMessengerCopyByDefault() {
        assertEquals("/DCIM/Camera/a.jpg", best(KeeperPolicy(preferCameraFolder = false), whatsApp, original))
    }

    @Test
    fun theUsersFirstRuleDecides() {
        val blurredBig = Candidate(file("/b/1.jpg", width = 4000, height = 3000), 10.0)
        val sharpSmall = Candidate(file("/b/2.jpg", width = 3000, height = 2000), 90.0)

        assertEquals("/b/1.jpg", best(KeeperPolicy(first = KeeperRule.MORE_PIXELS), blurredBig, sharpSmall))
        assertEquals("/b/2.jpg", best(KeeperPolicy(first = KeeperRule.SHARPER), blurredBig, sharpSmall))
    }

    @Test
    fun inABurstOfEqualPhotosTheSharperWins() {
        val shaky = Candidate(file("/DCIM/Camera/1.jpg"), 40.0)
        val sharp = Candidate(file("/DCIM/Camera/2.jpg"), 80.0)

        assertEquals("/DCIM/Camera/2.jpg", best(KeeperPolicy(), shaky, sharp))
    }

    @Test
    fun nearlyEqualSharpnessIsATieAndTheNextRuleDecides() {
        val a = Candidate(file("/x/a.jpg", size = 1_000, dateTaken = 5), 100.0)
        val b = Candidate(file("/x/b.jpg", size = 2_000, dateTaken = 5), 101.0)

        assertEquals("/x/b.jpg", best(KeeperPolicy(first = KeeperRule.SHARPER), a, b), "larger file decides")
    }

    @Test
    fun identicalCopiesAreOrderedByPathWhenEverythingElseIsEqual() {
        val a = Candidate(file("/z/copy.jpg"), null)
        val b = Candidate(file("/a/copy.jpg"), null)

        assertEquals("/a/copy.jpg", best(KeeperPolicy(), a, b))
    }

    @Test
    fun qualityNeverPrefersALargerReSavedCopyOfFewerPixels() {
        val resavedLarge = Candidate(file("/a.jpg", size = 8_000_000, width = 1600, height = 1200), 50.0)
        val original12mp = Candidate(file("/b.jpg", size = 3_000_000, width = 4000, height = 3000), 50.0)

        assertEquals(original12mp, listOf(resavedLarge, original12mp).sortedWith(KeeperRules.quality).first())
    }

    @Test
    fun ofEqualPixelsTheLessCompressedFileIsBetterQuality() {
        val heavy = Candidate(file("/a.jpg", size = 500_000), 50.0)
        val light = Candidate(file("/b.jpg", size = 3_000_000), 50.0)

        assertEquals(light, listOf(heavy, light).sortedWith(KeeperRules.quality).first())
    }
}
