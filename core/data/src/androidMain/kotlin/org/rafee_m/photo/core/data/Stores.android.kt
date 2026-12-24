package org.rafee_m.photo.core.data

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver

private const val DATABASE_NAME = "photo.db"

/** The app's stores, sharing one database. */
class Stores internal constructor(
    val sessions: SessionStore,
    val folders: FolderStore,
    val dedup: DedupStore,
    val hashes: HashCache,
    val renames: RenameJournal,
)

/**
 * Opens the app's database. Create one per process and share it.
 * Uses Android's built-in SQLite ([AndroidSQLiteDriver]) rather than a bundled copy, which would add
 * about 1 MB of native code per CPU architecture to the APK.
 *
 * @param inMemory for tests: keep everything in memory, nothing on disk.
 */
fun openStores(context: Context, inMemory: Boolean = false): Stores {
    val app = context.applicationContext
    val builder = if (inMemory) {
        Room.inMemoryDatabaseBuilder<PhotoDatabase>(app)
    } else {
        Room.databaseBuilder<PhotoDatabase>(app, app.getDatabasePath(DATABASE_NAME).absolutePath)
    }
    val db = builder.setDriver(AndroidSQLiteDriver()).build()
    return Stores(
        SessionStore(db, System::currentTimeMillis),
        FolderStore(db),
        DedupStore(db, System::currentTimeMillis),
        HashCache(db),
        RenameJournal(db, System::currentTimeMillis),
    )
}
