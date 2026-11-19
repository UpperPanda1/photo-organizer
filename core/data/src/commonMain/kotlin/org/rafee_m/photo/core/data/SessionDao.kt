package org.rafee_m.photo.core.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import org.rafee_m.photo.core.session.SortField

@Dao
internal interface SessionDao {
    @Insert
    suspend fun insertSession(session: SessionEntity): Long

    @Insert
    suspend fun insertItems(items: List<ItemEntity>)

    @Query(
        """
        SELECT s.*, COUNT(i.id) AS total,
            COALESCE(SUM(CASE WHEN i.decision = 'UNDECIDED' THEN 1 ELSE 0 END), 0) AS undecided
        FROM session s LEFT JOIN item i ON i.sessionId = s.id
        GROUP BY s.id
        ORDER BY s.updatedAt DESC
        """,
    )
    fun observeSessions(): Flow<List<SessionWithCounts>>

    @Query("SELECT * FROM session WHERE id = :id")
    suspend fun session(id: Long): SessionEntity?

    @Query("SELECT * FROM item WHERE sessionId = :sessionId ORDER BY position")
    suspend fun items(sessionId: Long): List<ItemEntity>

    @Update(entity = ItemEntity::class)
    suspend fun updateDecisions(rows: List<ItemDecisionRow>)

    @Update(entity = ItemEntity::class)
    suspend fun updatePositions(rows: List<ItemPositionRow>)

    @Query("UPDATE session SET cursor = :cursor, updatedAt = :now WHERE id = :id")
    suspend fun updateCursor(id: Long, cursor: Int, now: Long)

    @Query(
        "UPDATE session SET sortField = :field, ascending = :ascending, seed = :seed, updatedAt = :now WHERE id = :id",
    )
    suspend fun updateSort(id: Long, field: SortField, ascending: Boolean, seed: Long, now: Long)

    @Query("UPDATE session SET name = :name, updatedAt = :now WHERE id = :id")
    suspend fun rename(id: Long, name: String, now: Long)

    @Query("DELETE FROM item WHERE id IN (:ids)")
    suspend fun deleteItems(ids: List<Long>)

    @Query("DELETE FROM session WHERE id = :id")
    suspend fun delete(id: Long)
}
