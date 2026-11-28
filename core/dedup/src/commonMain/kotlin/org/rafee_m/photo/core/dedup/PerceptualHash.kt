package org.rafee_m.photo.core.dedup

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * What a photo's pixels say about it, computed once per photo and cached.
 *
 * @property hash 64-bit perceptual hash (only the low 63 bits are used).
 * @property variants the hashes of the photo mirrored, flipped and turned (7, in a fixed order), or null when not
 *   computed. Comparing a photo's variants with another's [hash] finds turned and mirrored copies.
 * @property quality variance of the frequencies the hash is built from: near 0 for a blank picture.
 * @property sharpness variance of the Laplacian at [DedupParameters.SHARPNESS_SIDE]: higher = sharper.
 * @property width the decoded picture's width as shown (at the decode size: its shape, not its pixel count).
 * @property fullWidth the file's full width as its header gives it; 0 when unknown. With [fullHeight] it stands in for
 *   the pixel count when the listing did not know it (files found only in hidden folders).
 */
class Fingerprint(
    val hash: Long,
    val variants: LongArray?,
    val quality: Double,
    val sharpness: Double,
    val width: Int,
    val height: Int,
    val fullWidth: Int = 0,
    val fullHeight: Int = 0,
) {
    /** Too blank for its hash to mean anything (`DedupParameters.MIN_QUALITY`). */
    val isBlank: Boolean get() = quality < DedupParameters.MIN_QUALITY
}

/**
 * pHash with a median threshold: the picture shrunk to 32 × 32 (area average), its 2-D DCT, the 8 × 8 lowest
 * frequencies without the constant one (63 values), one bit per value above their median. Compressing, resizing
 * and small brightness changes barely move these frequencies; a different picture moves about half the bits.
 */
object PerceptualHash {
    private const val SIDE = 32
    private const val LOW = 8
    private const val LAST_BIT = LOW * LOW - 1
    private const val ORIENTATIONS = 8
    private const val NEIGHBOURS = 4
    private const val MIN_SIDE = 3

    /** cos table of the orthonormal DCT-II: row u, column x (only the [LOW] lowest frequencies are needed). */
    private val basis: Array<DoubleArray> = Array(LOW) { u ->
        val scale = if (u == 0) sqrt(1.0 / SIDE) else sqrt(2.0 / SIDE)
        DoubleArray(SIDE) { x -> scale * cos(PI * (2 * x + 1) * u / (2 * SIDE)) }
    }

    /** [fullWidth] and [fullHeight]: the file's size before the decode shrank it (0 when unknown). */
    fun fingerprint(image: GreyImage, withVariants: Boolean, fullWidth: Int = 0, fullHeight: Int = 0): Fingerprint {
        val block = lowFrequencies(image.resampled(SIDE, SIDE))
        val variants = if (withVariants) LongArray(ORIENTATIONS - 1) { hashOf(orientation(block, it + 1)) } else null
        return Fingerprint(
            hash = hashOf(block),
            variants = variants,
            quality = acVariance(block),
            sharpness = sharpness(image),
            width = image.width,
            height = image.height,
            fullWidth = fullWidth,
            fullHeight = fullHeight,
        )
    }

    /** Bits that differ between two hashes. */
    fun distance(a: Long, b: Long): Int = (a xor b).countOneBits()

    /** The 8 × 8 lowest frequencies of a 32 × 32 picture (row-major: [u * 8 + v], u vertical, v horizontal). */
    internal fun lowFrequencies(pixels: FloatArray): DoubleArray {
        // Rows first: for every image row y, its LOW horizontal frequencies; then down the columns.
        val rows = DoubleArray(SIDE * LOW)
        for (y in 0 until SIDE) {
            for (v in 0 until LOW) {
                var sum = 0.0
                val b = basis[v]
                for (x in 0 until SIDE) sum += b[x] * pixels[y * SIDE + x]
                rows[y * LOW + v] = sum
            }
        }
        val block = DoubleArray(LOW * LOW)
        for (u in 0 until LOW) {
            val b = basis[u]
            for (v in 0 until LOW) {
                var sum = 0.0
                for (y in 0 until SIDE) sum += b[y] * rows[y * LOW + v]
                block[u * LOW + v] = sum
            }
        }
        return block
    }

    /**
     * The same picture's frequencies after one of the 8 mirror/turn symmetries ([index] 0 = itself): mirroring
     * left-right multiplies column v by (−1)^v, up-down row u by (−1)^u, and transposing the picture transposes the
     * block. Exact for the DCT, so no second decode is needed.
     */
    internal fun orientation(block: DoubleArray, index: Int): DoubleArray {
        val transpose = index >= ORIENTATIONS / 2
        val flipRows = index and 1 != 0
        val flipColumns = index and 2 != 0
        return DoubleArray(LOW * LOW) { i ->
            val u = i / LOW
            val v = i % LOW
            val value = if (transpose) block[v * LOW + u] else block[i]
            val sign = (if (flipRows && u % 2 == 1) -1 else 1) * (if (flipColumns && v % 2 == 1) -1 else 1)
            value * sign
        }
    }

    /** One bit per frequency (constant one excluded) above the median of the 63. */
    private fun hashOf(block: DoubleArray): Long {
        val ac = block.copyOfRange(1, block.size)
        val median = ac.sortedArray()[ac.size / 2]
        var hash = 0L
        for (i in 0 until LAST_BIT) if (ac[i] > median) hash = hash or (1L shl i)
        return hash
    }

    private fun acVariance(block: DoubleArray): Double {
        val ac = block.copyOfRange(1, block.size)
        val mean = ac.average()
        return ac.sumOf { (it - mean) * (it - mean) } / ac.size
    }

    /** Variance of the 4-neighbour Laplacian of the picture shrunk to [DedupParameters.SHARPNESS_SIDE]. */
    internal fun sharpness(image: GreyImage): Double {
        val small = image.scaledToFit(DedupParameters.SHARPNESS_SIDE)
        val w = small.width
        val h = small.height
        if (w < MIN_SIDE || h < MIN_SIDE) return 0.0
        var sum = 0.0
        var squares = 0.0
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val around = small[x - 1, y] + small[x + 1, y] + small[x, y - 1] + small[x, y + 1]
                val laplacian = (around - NEIGHBOURS * small[x, y]).toDouble()
                sum += laplacian
                squares += laplacian * laplacian
            }
        }
        val n = (w - 2).toDouble() * (h - 2)
        val mean = sum / n
        return squares / n - mean * mean
    }
}
