package org.rafee_m.photo.core.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SortField

@Entity(tableName = "session")
internal data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Paths joined by [SOURCE_SEPARATOR]. */
    val sources: String,
    /** Bit per [MediaType] ordinal. */
    val mediaTypes: Int,
    val sortField: SortField,
    val ascending: Boolean,
    val seed: Long,
    val cursor: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "item",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId", "position")],
)
internal data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    /** Place in the session's order; rewritten only when the user re-sorts. */
    val position: Int,
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val dateTaken: Long,
    val dateModified: Long,
    val type: MediaType,
    val decision: Decision,
    val targetFolderId: Long?,
)

/** A target folder (version 2). [position] is the order in the tray: the order folders were added. */
@Entity(tableName = "folder", indices = [Index("path", unique = true)])
internal data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val path: String,
    val name: String,
    val colorIndex: Int,
    val position: Int,
)

/** Partial row for saving a decision without rewriting the whole item. */
internal data class ItemDecisionRow(
    val id: Long,
    val decision: Decision,
    val targetFolderId: Long?,
)

/** Partial row for saving a new order. */
internal data class ItemPositionRow(val id: Long, val position: Int)

/** A session row plus the counts the session list shows. */
internal data class SessionWithCounts(
    val id: Long,
    val name: String,
    val sources: String,
    val mediaTypes: Int,
    val sortField: SortField,
    val ascending: Boolean,
    val seed: Long,
    val cursor: Int,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(name = "total") val total: Int,
    @ColumnInfo(name = "undecided") val undecided: Int,
)

/** NUL cannot occur in a file path, so it separates paths safely. */
internal const val SOURCE_SEPARATOR = "\u0000"
