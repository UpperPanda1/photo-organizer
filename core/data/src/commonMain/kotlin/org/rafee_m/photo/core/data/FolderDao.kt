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
}
