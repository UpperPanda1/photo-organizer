package org.rafee_m.photo.core.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

/** The journal of batch renames, and every saved path that has to follow one. */
@Dao
internal interface RenameDao {
    @Query("SELECT * FROM rename_batch ORDER BY id DESC LIMIT 1")
    fun observeLast(): Flow<RenameBatchEntity?>

    @Query("SELECT * FROM rename_batch ORDER BY id DESC LIMIT 1")
    suspend fun last(): RenameBatchEntity?

    @Query("SELECT * FROM rename_step WHERE batchId = :batchId ORDER BY position")
    suspend fun steps(batchId: Long): List<RenameStepEntity>

    @Insert
    suspend fun insertBatch(batch: RenameBatchEntity): Long

    @Insert
    suspend fun insertSteps(steps: List<RenameStepEntity>)

    @Query("UPDATE rename_batch SET done = :done WHERE id = :id")
    suspend fun setDone(id: Long, done: Int)

    @Query("UPDATE rename_batch SET total = :total, undoing = 1 WHERE id = :id")
    suspend fun setUndoing(id: Long, total: Int)

    @Query("DELETE FROM rename_step WHERE batchId = :batchId AND position >= :position")
    suspend fun deleteStepsFrom(batchId: Long, position: Int)

    @Query("DELETE FROM rename_batch WHERE id = :id")
    suspend fun deleteBatch(id: Long)

    @Query("DELETE FROM rename_batch WHERE id < :id")
    suspend fun deleteBatchesBefore(id: Long)

    @Query("DELETE FROM rename_batch")
    suspend fun clear()

    @Query("SELECT id, path, name FROM item WHERE path IN (:paths)")
    suspend fun itemsAt(paths: List<String>): List<ItemPathRow>

    @Update(entity = ItemEntity::class)
    suspend fun updateItems(rows: List<ItemPathRow>)

    @Query("SELECT id, sources FROM session")
    suspend fun sessionSources(): List<SourcesRow>

    @Update(entity = SessionEntity::class)
    suspend fun updateSessionSources(rows: List<SourcesRow>)

    @Query("SELECT id, sources FROM dedup_session")
    suspend fun dedupSources(): List<SourcesRow>

    @Update(entity = DedupSessionEntity::class)
    suspend fun updateDedupSources(rows: List<SourcesRow>)

    @Query("SELECT * FROM dedup_mark WHERE path IN (:paths)")
    suspend fun marksAt(paths: List<String>): List<DedupMarkEntity>

    @Query("SELECT * FROM pair_verdict WHERE pathA IN (:paths) OR pathB IN (:paths)")
    suspend fun verdictsWith(paths: List<String>): List<PairVerdictEntity>
}
