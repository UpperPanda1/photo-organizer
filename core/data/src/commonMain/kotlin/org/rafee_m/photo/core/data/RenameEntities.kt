package org.rafee_m.photo.core.data

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey

/**
 * A batch rename, written before its first file is touched, so it can be finished or undone after the app was cut off
 * (version 6). Only the last one is kept, and the one before it until a file is renamed. [done] of its [total] steps
 * are known to be carried out; the storage can be a little ahead. [undoing]: its last steps are the way back.
 */
@Entity(tableName = "rename_batch")
internal data class RenameBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Part of the batch's temporary names. */
    val tag: String,
    val startedAt: Long,
    /** Photos and videos that get another name, for the user (steps count followers and temporary names too). */
    val photos: Int,
    val done: Int,
    val total: Int,
    val undoing: Boolean,
)

/** One rename of a batch (version 6), with the size and date by which its file is recognised. */
@Entity(
    tableName = "rename_step",
    primaryKeys = ["batchId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = RenameBatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class RenameStepEntity(
    val batchId: Long,
    val position: Int,
    val fromPath: String,
    val toPath: String,
    val sizeBytes: Long,
    val modifiedMillis: Long,
)

/** Partial row for an item whose file got another name. */
internal data class ItemPathRow(val id: Long, val path: String, val name: String)

/** A session's sources: single files can be among them. */
internal data class SourcesRow(val id: Long, val sources: String)
