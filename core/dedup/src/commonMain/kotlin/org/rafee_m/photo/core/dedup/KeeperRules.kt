package org.rafee_m.photo.core.dedup

import kotlin.math.floor
import kotlin.math.ln

/** What makes one copy better than another. */
enum class KeeperRule { MORE_PIXELS, SHARPER, CAMERA_ORIGINAL, LARGER_FILE, OLDER }

/**
 * Which copy of a set is kept: by [first], then by the other rules in their default order. With [preferCameraFolder]
 * a copy in a camera folder wins between photos of equal pixel count, right after the pixels are compared and never
 * before (owner, 2026-12-23): a small copy in `DCIM` would otherwise be kept over the full-size photo.
 */
data class KeeperPolicy(val preferCameraFolder: Boolean = true, val first: KeeperRule = KeeperRule.MORE_PIXELS) {
    val order: List<KeeperRule> get() = listOf(first) + (KeeperRule.entries - first)
}

/** A file with what the rules need beyond the listing: its sharpness (null when not measured). */
class Candidate(val file: MediaFile, val sharpness: Double?)

object KeeperRules {
    /**
     * Sharpness compares in steps of this ratio, so values this close are usually equal (the same picture decoded
     * twice differs by noise). Steps, not a tolerance between two values: a tolerance is not transitive (a ≈ b,
     * b ≈ c, a > c), and an inconsistent order can make a sort throw.
     */
    private val SHARPNESS_STEP = ln(1.02)

    /** Best first; equal on every rule → by path, so the order never depends on how files were listed. */
    fun comparator(policy: KeeperPolicy): Comparator<Candidate> {
        val folder = compareByDescending<Candidate> { it.file.inCameraFolder }
        return policy.order.fold(Comparator<Candidate> { _, _ -> 0 }) { order, rule ->
            val next = order.then(rule.comparator())
            if (rule == KeeperRule.MORE_PIXELS && policy.preferCameraFolder) next.then(folder) else next
        }.thenBy { it.file.path }
    }

    /**
     * "Best quality first" inside a set: more pixels, sharper, the camera's original, then the larger file (at equal
     * pixels: less compressed). Never by file size alone: a re-saved copy can be larger and worse.
     */
    val quality: Comparator<Candidate> = KeeperRule.MORE_PIXELS.comparator()
        .then(KeeperRule.SHARPER.comparator())
        .then(KeeperRule.CAMERA_ORIGINAL.comparator())
        .then(KeeperRule.LARGER_FILE.comparator())
        .thenBy { it.file.path }

    private fun KeeperRule.comparator(): Comparator<Candidate> = when (this) {
        KeeperRule.MORE_PIXELS -> compareByDescending { it.file.pixels }
        KeeperRule.SHARPER -> Comparator { a, b -> sharper(a.sharpness, b.sharpness) }
        KeeperRule.CAMERA_ORIGINAL -> compareByDescending { it.file.dateTaken != null }
        KeeperRule.LARGER_FILE -> compareByDescending { it.file.sizeBytes }
        KeeperRule.OLDER -> compareBy { it.file.dateTaken ?: it.file.modifiedMillis }
    }

    /** Higher sharpness first (in [SHARPNESS_STEP]s); unknown last. */
    private fun sharper(a: Double?, b: Double?): Int = when {
        a == null && b == null -> 0
        a == null -> 1
        b == null -> -1
        else -> step(b).compareTo(step(a))
    }

    private fun step(sharpness: Double): Long =
        if (sharpness <= 0.0) Long.MIN_VALUE else floor(ln(sharpness) / SHARPNESS_STEP).toLong()
}
