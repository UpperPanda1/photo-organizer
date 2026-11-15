package org.rafee_m.photo.core.data

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor

/**
 * The app's database. Raise [version] for every schema change and add a migration; the exported schema
 * of each version is committed under `core/data/schemas/`.
 */
@Database(entities = [SessionEntity::class, ItemEntity::class], version = 1, exportSchema = true)
@ConstructedBy(PhotoDatabaseConstructor::class)
internal abstract class PhotoDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
}

// The Room compiler generates the `actual` object.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
internal expect object PhotoDatabaseConstructor : RoomDatabaseConstructor<PhotoDatabase> {
    override fun initialize(): PhotoDatabase
}
