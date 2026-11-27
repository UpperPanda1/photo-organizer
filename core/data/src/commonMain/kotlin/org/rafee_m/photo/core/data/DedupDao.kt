package org.rafee_m.photo.core.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface DedupDao {
    @Query("SELECT * FROM file_hash WHERE path IN (:paths)")
    suspend fun hashes(paths: List<String>): List<FileHashEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putHashes(rows: List<FileHashEntity>)

    @Query("SELECT path FROM file_hash WHERE path LIKE :pattern ESCAPE '\\'")
    suspend fun hashedPathsLike(pattern: String): List<String>

    @Query("DELETE FROM file_hash WHERE path IN (:paths)")
    suspend fun deleteHashes(paths: List<String>)

    @Query("UPDATE file_hash SET path = :to WHERE path = :from")
    suspend fun moveHash(from: String, to: String)

    @Query("SELECT COUNT(*) FROM file_hash")
    fun observeHashCount(): Flow<Int>

    @Query("DELETE FROM file_hash")
    suspend fun clearHashes()

    @Query("SELECT * FROM pair_verdict WHERE pathA = :a AND pathB = :b")
    suspend fun verdict(a: String, b: String): PairVerdictEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putVerdicts(rows: List<PairVerdictEntity>)

    @Query("DELETE FROM pair_verdict WHERE pathA IN (:paths) OR pathB IN (:paths)")
    suspend fun deleteVerdicts(paths: List<String>)

    @Query("DELETE FROM pair_verdict")
    suspend fun clearVerdicts()

    @Insert
    suspend fun insertSession(session: DedupSessionEntity): Long

    @Query("SELECT * FROM dedup_session ORDER BY updatedAt DESC")
    fun observeSessions(): Flow<List<DedupSessionEntity>>

    @Query("SELECT * FROM dedup_session WHERE id = :id")
    suspend fun session(id: Long): DedupSessionEntity?

    @Query("UPDATE dedup_session SET name = :name, updatedAt = :now WHERE id = :id")
    suspend fun rename(id: Long, name: String, now: Long)

    @Query(
        "UPDATE dedup_session SET scannedAt = :now, updatedAt = :now, setCount = :sets, freeableBytes = :bytes " +
            "WHERE id = :id",
    )
    suspend fun saveSummary(id: Long, sets: Int, bytes: Long, now: Long)

    @Query("DELETE FROM dedup_session WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("SELECT * FROM dedup_mark WHERE sessionId = :sessionId")
    suspend fun marks(sessionId: Long): List<DedupMarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMarks(rows: List<DedupMarkEntity>)

    @Query("DELETE FROM dedup_mark WHERE sessionId = :sessionId AND path IN (:paths)")
    suspend fun deleteMarks(sessionId: Long, paths: List<String>)

    @Query("DELETE FROM dedup_mark WHERE path IN (:paths)")
    suspend fun deleteMarksEverywhere(paths: List<String>)

    @Query("SELECT * FROM not_duplicate")
    suspend fun notDuplicates(): List<NotDuplicateEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun putNotDuplicates(rows: List<NotDuplicateEntity>)
}
