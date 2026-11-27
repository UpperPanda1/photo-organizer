package org.rafee_m.photo.core.dedup

import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generated "photos": textured scenes of shapes on a noisy, shaded background, so hashing and keypoint tests run
 * on pictures with photo-like structure without any binary file in the repository.
 */
internal object TestImages {
    /** A scene of rectangles and discs drawn from [seed]. */
    fun scene(seed: Int, width: Int = 512, height: Int = 384): GreyImage {
        val random = Random(seed)
        // Each scene lit from its own direction, as unrelated photos are.
        val gx = random.nextFloat() * 160f - 80f
        val gy = random.nextFloat() * 160f - 80f
        val base = 80f + random.nextFloat() * 80f
        val values = FloatArray(width * height) { i ->
            val x = i % width
            val y = i / width
            base + gx * x / width + gy * y / height + random.nextFloat() * 6f
        }
        repeat(SHAPES) {
            val cx = random.nextInt(width)
            val cy = random.nextInt(height)
            val r = 10 + random.nextInt(width / 6)
            val tone = random.nextInt(256).toFloat()
            val disc = random.nextBoolean()
            for (y in maxOf(0, cy - r) until minOf(height, cy + r)) {
                for (x in maxOf(0, cx - r) until minOf(width, cx + r)) {
                    val inside = !disc || (x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r
                    if (inside) values[y * width + x] = tone + random.nextFloat() * 4f
                }
            }
        }
        return of(width, height, values)
    }

    /** One grey value everywhere, with a little noise (a photo of a wall, a pocket shot). */
    fun blank(width: Int = 512, height: Int = 384, tone: Int = 40, seed: Int = 1): GreyImage {
        val random = Random(seed)
        return of(width, height, FloatArray(width * height) { tone + random.nextFloat() * 2f })
    }

    fun mirrored(image: GreyImage) = transformed(image, image.width, image.height) { x, y -> image.width - 1 - x to y }

    fun flipped(image: GreyImage) = transformed(image, image.width, image.height) { x, y -> x to image.height - 1 - y }

    fun transposed(image: GreyImage) = transformed(image, image.height, image.width) { x, y -> y to x }

    /** Brightness and contrast changed: value × [gain] + [offset]. */
    fun adjusted(image: GreyImage, gain: Float, offset: Float): GreyImage {
        val values = FloatArray(image.pixels.size) { image.pixels[it].toUByte().toFloat() * gain + offset }
        return of(image.width, image.height, values)
    }

    /** A crop keeping [fraction] of each side, centred. */
    fun cropped(image: GreyImage, fraction: Float): GreyImage {
        val w = (image.width * fraction).roundToInt()
        val h = (image.height * fraction).roundToInt()
        val left = (image.width - w) / 2
        val top = (image.height - h) / 2
        return transformed(image, w, h) { x, y -> x + left to y + top }
    }

    /**
     * The camera moved: the scene turned by [degrees], scaled by [scale] and shifted by ([dx], [dy]) pixels about the
     * centre, sampled bilinearly; outside the original stays at its edge.
     */
    fun moved(image: GreyImage, degrees: Double, scale: Double, dx: Double, dy: Double): GreyImage {
        val angle = degrees * kotlin.math.PI / 180
        val c = cos(angle)
        val s = sin(angle)
        val cx = image.width / 2.0
        val cy = image.height / 2.0
        val out = FloatArray(image.pixels.size)
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                // Inverse mapping: where in the original this pixel comes from.
                val px = (x - cx - dx) / scale
                val py = (y - cy - dy) / scale
                val sx = (c * px + s * py + cx).coerceIn(0.0, image.width - 1.001)
                val sy = (-s * px + c * py + cy).coerceIn(0.0, image.height - 1.001)
                out[y * image.width + x] = bilinear(image, sx, sy)
            }
        }
        return of(image.width, image.height, out)
    }

    /** A box blur of [radius] pixels (an out-of-focus or shaken shot). */
    fun blurred(image: GreyImage, radius: Int): GreyImage {
        val out = FloatArray(image.pixels.size)
        forEachPixel(image.width, image.height) { x, y ->
            val xs = maxOf(0, x - radius)..minOf(image.width - 1, x + radius)
            val ys = maxOf(0, y - radius)..minOf(image.height - 1, y + radius)
            out[y * image.width + x] = mean(image, xs, ys)
        }
        return of(image.width, image.height, out)
    }

    /** The picture shrunk to [width] wide (a messenger's copy), keeping its shape. */
    fun shrunk(image: GreyImage, width: Int): GreyImage {
        val height = maxOf(1, image.height * width / image.width)
        return of(width, height, image.resampled(width, height))
    }

    /** Values rounded the way a lossy re-save would: blocks of 8 × 8 pulled towards their mean. */
    fun recompressed(image: GreyImage, strength: Float): GreyImage {
        val out = FloatArray(image.pixels.size)
        forEachPixel(image.width, image.height) { x, y ->
            val bx = x / BLOCK * BLOCK
            val by = y / BLOCK * BLOCK
            val xs = bx until minOf(bx + BLOCK, image.width)
            val ys = by until minOf(by + BLOCK, image.height)
            out[y * image.width + x] = image[x, y] * (1 - strength) + mean(image, xs, ys) * strength
        }
        return of(image.width, image.height, out)
    }

    private inline fun forEachPixel(width: Int, height: Int, action: (Int, Int) -> Unit) {
        for (i in 0 until width * height) action(i % width, i / width)
    }

    private fun mean(image: GreyImage, xs: IntRange, ys: IntRange): Float {
        var sum = 0f
        for (y in ys) for (x in xs) sum += image[x, y]
        return sum / (xs.count() * ys.count())
    }

    fun of(width: Int, height: Int, values: FloatArray) =
        GreyImage(width, height, ByteArray(values.size) { values[it].roundToInt().coerceIn(0, 255).toByte() })

    private fun transformed(image: GreyImage, width: Int, height: Int, from: (Int, Int) -> Pair<Int, Int>): GreyImage {
        val pixels = ByteArray(width * height)
        for (y in 0 until height) for (x in 0 until width) {
            val (sx, sy) = from(x, y)
            pixels[y * width + x] = image.pixels[sy * image.width + sx]
        }
        return GreyImage(width, height, pixels)
    }

    private fun bilinear(image: GreyImage, x: Double, y: Double): Float {
        val x0 = x.toInt()
        val y0 = y.toInt()
        val fx = (x - x0).toFloat()
        val fy = (y - y0).toFloat()
        val top = image[x0, y0] * (1 - fx) + image[x0 + 1, y0] * fx
        val bottom = image[x0, y0 + 1] * (1 - fx) + image[x0 + 1, y0 + 1] * fx
        return top * (1 - fy) + bottom * fy
    }

    private const val SHAPES = 40
    private const val BLOCK = 8
}
