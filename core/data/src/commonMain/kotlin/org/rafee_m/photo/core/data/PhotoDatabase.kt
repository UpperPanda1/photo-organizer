package org.rafee_m.photo.core.data

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * The app's database. Raise [version] for every schema change and add a migration; the exported schema
 * of each version is committed under `core/data/schemas/`.
 *
 * History: 1 = sessions and items; 2 = target folders (new table, automatic migration); 3 = folders per session
 * and universal folders ([FoldersPerSession]); 4 = the deduplicator's tables (new tables, automatic migration);
 * 5 = each photo's full size in `file_hash` (two nullable columns, automatic migration);
 * 6 = the journal of batch renames (new tables, automatic migration).
 */
@Database(
    entities = [
        SessionEntity::class,
        ItemEntity::class,
        FolderEntity::class,
        SessionFolderEntity::class,
        FileHashEntity::class,
        DedupSessionEntity::class,
        DedupMarkEntity::class,
        NotDuplicateEntity::class,
        PairVerdictEntity::class,
        RenameBatchEntity::class,
        RenameStepEntity::class,
    ],
    version = 6,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3, spec = FoldersPerSession::class),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
    ],
)
@ConstructedBy(PhotoDatabaseConstructor::class)
internal abstract class PhotoDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao

    abstract fun folderDao(): FolderDao

    abstract fun dedupDao(): DedupDao

    abstract fun renameDao(): RenameDao
}

/**
 * 2 → 3: folders were shared by every session. Each existing session keeps all of them, in their tray order, so
 * nothing changes for the user; new sessions start with the folders chosen for them.
 */
internal class FoldersPerSession : AutoMigrationSpec {
    override suspend fun onPostMigrate(connection: SQLiteConnection) {
        connection.execSQL(
            "INSERT INTO session_folder (sessionId, folderId, position) " +
                "SELECT session.id, folder.id, folder.position FROM session, folder",
        )
    }
}

// The Room compiler generates the `actual` object.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
internal expect object PhotoDatabaseConstructor : RoomDatabaseConstructor<PhotoDatabase> {
    override fun initialize(): PhotoDatabase
}
