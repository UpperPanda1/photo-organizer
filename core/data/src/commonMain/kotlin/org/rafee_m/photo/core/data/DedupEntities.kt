package org.rafee_m.photo.core.data

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey

/**
 * What the deduplicator learned about a file (version 4). Valid while [size], [modified], [orientation] and (when
 * both are known) [generation] still match the listing; [fingerprintVersion] invalidates the fingerprint alone when
 * the algorithm changes. [decodeFailed]: the file could not be decoded — not tried again until it changes.
 * [width] and [height] are the decoded picture's (its shape); [fullWidth] and [fullHeight] the file's own size from its
 * header, as shown (version 5; 0 when the header gave none, null in rows saved before).
 */
@Entity(tableName = "file_hash")
@Suppress("LongParameterList") // one parameter per column
internal class FileHashEntity(
    @PrimaryKey val path: String,
    val size: Long,
    val modified: Long,
    val orientation: Int,
    val generation: Long?,
    val sampleDigest: String?,
    val fullDigest: String?,
    val hash: Long?,
    /** The 7 orientation variants, 8 bytes each, or null when not computed. */
    val variants: ByteArray?,
    val quality: Double?,
    val sharpness: Double?,
    val width: Int?,
    val height: Int?,
    val fingerprintVersion: Int?,
    val decodeFailed: Boolean,
    val fullWidth: Int? = null,
    val fullHeight: Int? = null,
)

/** One deduplicator session: what was picked, and the last scan's summary for the list (version 4). */
@Entity(tableName = "dedup_session")
internal data class DedupSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Paths joined by [SOURCE_SEPARATOR]. */
    val sources: String,
    /** Bit per media type ordinal. */
    val mediaTypes: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val scannedAt: Long?,
    val setCount: Int,
    val freeableBytes: Long,
)

/** The user's choice for one file of a session: keep or delete (version 4). Deleted with its session. */
@Entity(
    tableName = "dedup_mark",
    primaryKeys = ["sessionId", "path"],
    foreignKeys = [
        ForeignKey(
            entity = DedupSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class DedupMarkEntity(val sessionId: Long, val path: String, val keep: Boolean)

/** Two photos the user said are not duplicates, by size and hash (version 4). */
@Entity(tableName = "not_duplicate", primaryKeys = ["aSize", "aHash", "bSize", "bHash"])
internal data class NotDuplicateEntity(val aSize: Long, val aHash: Long, val bSize: Long, val bHash: Long)

/** ORB's verdict for two files, valid while both are unchanged (version 4). [pathA] < [pathB]. */
@Entity(tableName = "pair_verdict", primaryKeys = ["pathA", "pathB"])
internal data class PairVerdictEntity(
    val pathA: String,
    val pathB: String,
    val sizeA: Long,
    val modifiedA: Long,
    val sizeB: Long,
    val modifiedB: Long,
    val inliers: Int,
)
