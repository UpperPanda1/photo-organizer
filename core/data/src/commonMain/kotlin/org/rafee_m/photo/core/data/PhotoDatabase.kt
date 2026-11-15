package org.rafee_m.photo.core.data

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor

/**
 * The app's database. Raise [version] for every schema change and add a migration; the exported schema
 * of each version is committed under `core/data/schemas/`.
 *
 * History: 1 = sessions and items; 2 = target folders (new table, automatic migration).
 */
@Database(
    entities = [SessionEntity::class, ItemEntity::class, FolderEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@ConstructedBy(PhotoDatabaseConstructor::class)
internal abstract class PhotoDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao

    abstract fun folderDao(): FolderDao
}

// The Room compiler generates the `actual` object.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
internal expect object PhotoDatabaseConstructor : RoomDatabaseConstructor<PhotoDatabase> {
    override fun initialize(): PhotoDatabase
}
