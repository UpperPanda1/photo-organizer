package org.rafee_m.photo.core.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.rafee_m.photo.core.dedup.DedupParameters
import org.rafee_m.photo.core.dedup.DedupReader
import org.rafee_m.photo.core.dedup.Fingerprint
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.dedup.Orb
import org.rafee_m.photo.core.dedup.OrbFeatures
import org.rafee_m.photo.core.dedup.PerceptualHash

/**
 * [DedupReader] over [files] with [cache], for a scan of [listed]: a result saved for an unchanged file is returned
 * without touching the file; new results are saved in batches (`project.md` §5.6 rule 6). Safe from several coroutines
 * at once.
 */
@Suppress("TooManyFunctions") // the reader's six operations plus their cache helpers
internal class CachedReader(
    private val files: DedupFiles,
    private val cache: HashCache,
    private val listed: List<MediaFile>,
    saved: Map<String, FileHashEntity>,
) : DedupReader {
    private val lock = Mutex()
    private val rows = HashMap(saved)
    private val pending = LinkedHashMap<String, FileHashEntity>()
    private val verdicts = ArrayList<PairVerdictEntity>()
    private val reusedPaths = HashSet<String>()

    /** Read when the first pair is judged (many scans judge none), then kept up to date with this scan's own. */
    private var savedVerdicts: SavedVerdicts? = null

    /** Files whose saved results were used instead of reading them. */
    val reused: Int get() = reusedPaths.size

    override suspend fun sample(file: MediaFile): String? =
        cached(file) { it.sampleDigest } ?: files.sampleDigest(file.path)?.also { digest ->
            update(file) { it.copy(sampleDigest = digest) }
        }

    override suspend fun full(file: MediaFile): String? =
        cached(file) { it.fullDigest } ?: files.fullDigest(file.path)?.also { digest ->
            update(file) { it.copy(fullDigest = digest) }
        }

    override suspend fun fingerprint(file: MediaFile, withVariants: Boolean): Fingerprint? {
        val row = validRow(file)?.takeIf { it.fingerprintVersion == DedupParameters.FINGERPRINT_VERSION }
        // Saved before full sizes were (database version 5): decoded again only where the listing knows no size.
        val sizeMissing = row?.fullWidth == null && (file.width <= 0 || file.height <= 0)
        val saved = row?.toFingerprint(withVariants)?.takeUnless { sizeMissing }
        return when {
            row != null && row.decodeFailed -> null.also { markReused(file) }
            saved != null -> saved.also { markReused(file) }
            else -> decode(file, withVariants)
        }
    }

    /** Saved either way, except a failure of this time only (memory, a read error): the next scan tries again. */
    private suspend fun decode(file: MediaFile, withVariants: Boolean): Fingerprint? =
        when (val decoded = files.decodeGrey(file.path)) {
            is Decoded.Image -> PerceptualHash.fingerprint(
                decoded.grey,
                withVariants,
                decoded.fullWidth,
                decoded.fullHeight,
            ).also { print ->
                update(file) { it.withFingerprint(print) }
            }
            Decoded.Unreadable -> null.also { update(file) { it.withFingerprint(null) } }
            Decoded.Failed -> null
        }

    override suspend fun features(file: MediaFile): OrbFeatures? {
        val decoded = files.decodeGrey(file.path) as? Decoded.Image ?: return null
        return Orb.features(decoded.grey.scaledToFit(DedupParameters.DECODE_SIDE))
    }

    override suspend fun verdict(a: MediaFile, b: MediaFile): Int? = lock.withLock { savedVerdicts()[a, b] }

    /** Call with [lock] held. */
    private suspend fun savedVerdicts(): SavedVerdicts =
        savedVerdicts ?: cache.verdicts(listed).also { savedVerdicts = it }

    /** Kept with the other results and written in their batches (one transaction, not one per pair). */
    override suspend fun saveVerdict(a: MediaFile, b: MediaFile, inliers: Int) {
        val full = lock.withLock {
            verdicts += verdictRow(a, b, inliers)
            savedVerdicts()[a, b] = inliers
            pending.size + verdicts.size >= BATCH
        }
        if (full) flush()
    }

    /** Writes the results not saved yet. */
    suspend fun flush() {
        val (batch, pairs) = lock.withLock {
            (pending.values.toList() to verdicts.toList()).also {
                pending.clear()
                verdicts.clear()
            }
        }
        cache.put(batch, pairs)
    }

    private suspend fun <T> cached(file: MediaFile, value: (FileHashEntity) -> T?): T? =
        validRow(file)?.let(value)?.also { markReused(file) }

    private suspend fun validRow(file: MediaFile): FileHashEntity? = lock.withLock {
        rows[file.path]?.takeIf { it.matches(file) }
    }

    private suspend fun markReused(file: MediaFile) = lock.withLock { reusedPaths += file.path }

    private suspend fun update(file: MediaFile, change: (FileHashEntity) -> FileHashEntity) {
        val full = lock.withLock {
            val base = rows[file.path]?.takeIf { it.matches(file) } ?: emptyHashRow(file)
            val next = change(base)
            rows[file.path] = next
            pending[file.path] = next
            pending.size + verdicts.size >= BATCH
        }
        if (full) flush()
    }

    private companion object {
        const val BATCH = 200
    }
}

private fun FileHashEntity.matches(file: MediaFile): Boolean =
    size == file.sizeBytes && modified == file.modifiedMillis && orientation == file.orientation &&
        (generation == null || file.generation == null || generation == file.generation)

internal fun emptyHashRow(file: MediaFile) = FileHashEntity(
    path = file.path,
    size = file.sizeBytes,
    modified = file.modifiedMillis,
    orientation = file.orientation,
    generation = file.generation,
    sampleDigest = null,
    fullDigest = null,
    hash = null,
    variants = null,
    quality = null,
    sharpness = null,
    width = null,
    height = null,
    fingerprintVersion = null,
    decodeFailed = false,
)

/** The saved fingerprint, or null when there is none (or the variants are wanted and were not saved). */
private fun FileHashEntity.toFingerprint(withVariants: Boolean): Fingerprint? {
    val turned = variants?.let(::longsOf)
    val complete = hash != null && quality != null && sharpness != null
    return if (complete && (turned != null || !withVariants)) {
        Fingerprint(hash!!, turned, quality!!, sharpness!!, width ?: 0, height ?: 0, fullWidth ?: 0, fullHeight ?: 0)
    } else {
        null
    }
}

private fun FileHashEntity.withFingerprint(print: Fingerprint?) = copy(
    hash = print?.hash,
    variants = print?.variants?.let(::bytesOf),
    quality = print?.quality,
    sharpness = print?.sharpness,
    width = print?.width,
    height = print?.height,
    fingerprintVersion = DedupParameters.FINGERPRINT_VERSION,
    decodeFailed = print == null,
    // 0, not null, when the header gave none: "not known" is then saved, and not asked again.
    fullWidth = print?.fullWidth ?: 0,
    fullHeight = print?.fullHeight ?: 0,
)

@Suppress("LongParameterList") // a copy of every column, like a data class's copy
internal fun FileHashEntity.copy(
    sampleDigest: String? = this.sampleDigest,
    fullDigest: String? = this.fullDigest,
    hash: Long? = this.hash,
    variants: ByteArray? = this.variants,
    quality: Double? = this.quality,
    sharpness: Double? = this.sharpness,
    width: Int? = this.width,
    height: Int? = this.height,
    fingerprintVersion: Int? = this.fingerprintVersion,
    decodeFailed: Boolean = this.decodeFailed,
    fullWidth: Int? = this.fullWidth,
    fullHeight: Int? = this.fullHeight,
) = FileHashEntity(
    path, size, modified, orientation, generation, sampleDigest, fullDigest, hash, variants, quality, sharpness,
    width, height, fingerprintVersion, decodeFailed, fullWidth, fullHeight,
)

/**
 * The same file at [path]. Renaming raises Android's change counter though the content stays, so it is left open here:
 * size and date still have to match.
 */
internal fun FileHashEntity.renamed(path: String) = FileHashEntity(
    path, size, modified, orientation, generation = null, sampleDigest, fullDigest, hash, variants, quality, sharpness,
    width, height, fingerprintVersion, decodeFailed, fullWidth, fullHeight,
)

private fun bytesOf(longs: LongArray): ByteArray = ByteArray(longs.size * Long.SIZE_BYTES) { i ->
    (longs[i / Long.SIZE_BYTES] ushr (i % Long.SIZE_BYTES * Byte.SIZE_BITS)).toByte()
}

private fun longsOf(bytes: ByteArray): LongArray = LongArray(bytes.size / Long.SIZE_BYTES) { i ->
    var value = 0L
    for (b in 0 until Long.SIZE_BYTES) {
        value = value or ((bytes[i * Long.SIZE_BYTES + b].toLong() and BYTE_MASK) shl (b * Byte.SIZE_BITS))
    }
    value
}

private const val BYTE_MASK = 0xFFL
