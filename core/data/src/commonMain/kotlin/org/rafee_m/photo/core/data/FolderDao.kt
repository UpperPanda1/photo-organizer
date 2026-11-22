package org.rafee_m.photo.core.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface FolderDao {
    @Query("SELECT * FROM folder ORDER BY position")
    fun observe(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folder WHERE path = :path")
    suspend fun byPath(path: String): FolderEntity?

    @Query("SELECT COUNT(*) FROM folder")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(folder: FolderEntity): Long

    @Query(
        "SELECT folder.* FROM folder JOIN session_folder ON folder.id = session_folder.folderId " +
            "WHERE session_folder.sessionId = :sessionId ORDER BY session_folder.position",
    )
    fun observeSession(sessionId: Long): Flow<List<FolderEntity>>

    /** The position after the last folder of the session's tray (0 for an empty tray). */
    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM session_folder WHERE sessionId = :sessionId")
    suspend fun nextSessionPosition(sessionId: Long): Int

    @Query("DELETE FROM session_folder WHERE sessionId = :sessionId AND folderId = :folderId")
    suspend fun removeFromSession(sessionId: Long, folderId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSessionFolders(rows: List<SessionFolderEntity>)

    @Query("DELETE FROM session_folder WHERE sessionId = :sessionId")
    suspend fun clearSession(sessionId: Long)

    @Query("SELECT * FROM folder WHERE universalPosition IS NOT NULL ORDER BY universalPosition")
    suspend fun universal(): List<FolderEntity>

    @Query("SELECT * FROM folder WHERE universalPosition IS NOT NULL ORDER BY universalPosition")
    fun observeUniversal(): Flow<List<FolderEntity>>

    @Query("UPDATE folder SET universalPosition = NULL")
    suspend fun clearUniversal()

    @Query("UPDATE folder SET universalPosition = :position WHERE id = :id")
    suspend fun setUniversal(id: Long, position: Int)
}
