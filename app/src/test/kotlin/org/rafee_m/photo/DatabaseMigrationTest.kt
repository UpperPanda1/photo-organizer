package org.rafee_m.photo

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.BatchRenamer
import org.rafee_m.photo.core.data.DedupScanner
import org.rafee_m.photo.core.data.DedupScope
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.dedup.AnalysisOptions
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import java.io.File

/**
 * Upgrading keeps the user's sessions: a database written by an older version of the schema (built here from the
 * committed `<version>.json`) opens with today's code.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun schema(version: Int): JSONObject {
        val file = File("../core/data/schemas/org.rafee_m.photo.core.data.PhotoDatabase/$version.json")
        return JSONObject(file.readText()).getJSONObject("database")
    }

    /** Builds the database exactly as schema [version] (from its committed JSON) with one session in it. */
    private fun createDatabase(version: Int, extra: (SQLiteDatabase) -> Unit = {}) {
        val database = schema(version)
        val path = context.getDatabasePath("photo.db").apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(path, null).use { db ->
            val entities = database.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices")
                for (j in 0 until (indices?.length() ?: 0)) {
                    db.execSQL(indices!!.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setup = database.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            db.execSQL(
                "INSERT INTO session VALUES (1, 'Old', '/sd/DCIM', 1, 'DATE_TAKEN', 0, 0, 1, 0, 0)",
            )
            db.execSQL(
                "INSERT INTO item VALUES (1, 1, 0, '/sd/DCIM/a.jpg', 'a.jpg', 5, 1, 1, 'PHOTO', 'DELETE', NULL)",
            )
            db.execSQL(
                "INSERT INTO item VALUES (2, 1, 1, '/sd/DCIM/b.jpg', 'b.jpg', 5, 2, 2, 'PHOTO', 'UNDECIDED', NULL)",
            )
            extra(db)
            db.version = version
        }
    }

    @Test
    fun version1SessionsSurviveTheUpgradeAndFoldersWorkAfterwards() = runBlocking {
        createDatabase(1)

        val stores = openStores(context)
        val session = stores.sessions.load(1)!!
        val folder = stores.folders.add("/sd/Pictures/Cats/")

        assertEquals("Old", session.info.setup.name)
        assertEquals(1, session.info.cursor)
        assertEquals(listOf(Decision.DELETE, Decision.UNDECIDED), session.items.map { it.decision })
        assertEquals("Cats", folder.name)
        assertEquals(listOf(folder), stores.folders.folders.first())
    }

    /** Folders used to be shared by all sessions: after the upgrade each session keeps all of them, in tray order. */
    @Test
    fun version2SessionsKeepEveryFolderTheyHadInTheTray() = runBlocking {
        createDatabase(2) { db ->
            db.execSQL("INSERT INTO folder VALUES (1, '/sd/Dogs', 'Dogs', 0, 1)")
            db.execSQL("INSERT INTO folder VALUES (2, '/sd/Cats', 'Cats', 1, 0)")
            db.execSQL("UPDATE item SET decision = 'MOVE', targetFolderId = 1 WHERE id = 2")
        }

        val stores = openStores(context)

        assertEquals(listOf("Cats", "Dogs"), stores.folders.sessionFolders(1).first().map { it.name })
        assertEquals(listOf(false, false), stores.folders.sessionFolders(1).first().map { it.universal })
        assertEquals(1L, stores.sessions.load(1)!!.items[1].targetFolderId)
    }

    @Test
    fun foldersKeepTheOrderTheyWereAddedInAndAreNotDuplicated() = runBlocking {
        val folders = openStores(context, inMemory = true).folders
        val cats = folders.add("/sd/Cats")
        val trips = folders.add("/sd/Trips")
        val again = folders.add("/sd/Cats/")

        assertEquals(cats, again)
        assertEquals(listOf("Cats", "Trips"), folders.folders.first().map { it.name })
        assertEquals(listOf(0, 1), listOf(cats.colorIndex, trips.colorIndex))
    }

    /** Version 4 adds the deduplicator's tables: older sessions stay, and the new tables work at once. */
    @Test
    fun version3SessionsSurviveAndTheDeduplicatorTablesWork() = runBlocking {
        createDatabase(3) { db ->
            db.execSQL("INSERT INTO folder VALUES (1, '/sd/Dogs', 'Dogs', 0, 0, NULL)")
            db.execSQL("INSERT INTO session_folder VALUES (1, 1, 0)")
        }

        val stores = openStores(context)
        val dedup = stores.dedup.create("Camera", listOf("/sd/DCIM"), setOf(MediaType.PHOTO))
        stores.dedup.setMarks(dedup, mapOf("/sd/DCIM/a.jpg" to false))

        assertEquals("Old", stores.sessions.load(1)!!.info.setup.name)
        assertEquals(listOf("Dogs"), stores.folders.sessionFolders(1).first().map { it.name })
        assertEquals(mapOf("/sd/DCIM/a.jpg" to false), stores.dedup.marks(dedup))
    }

    /**
     * Version 5 saves each photo's full size. A fingerprint saved before has none: a file whose size only the decode
     * can tell (listed 0 × 0, from a hidden folder) is decoded once more; one whose size the listing knows is not.
     */
    @Test
    fun version4ResultsStayAndAHiddenFileWithoutItsFullSizeIsDecodedOnceMore() = runBlocking {
        val files = FakeDedupFiles()
        val hidden = files.photo(
            "/sd/Backup/a.jpg",
            FakeDedupFiles.picture(seed = 41),
            listed = 0 to 0,
            fullSize = 4032 to 3024,
        )
        val indexed = files.photo("/sd/DCIM/b.jpg", FakeDedupFiles.picture(seed = 42), fullSize = 4000 to 3000)
        createDatabase(4) { db ->
            for (file in listOf(hidden, indexed)) {
                // A complete version-4 row: digests, fingerprint (hash, quality, sharpness, decoded size), version 1.
                db.execSQL(
                    "INSERT INTO file_hash VALUES ('${file.path}', ${file.sizeBytes}, ${file.modifiedMillis}, " +
                        "0, NULL, NULL, NULL, 12345, NULL, 1000.0, 50.0, 512, 384, 1, 0)",
                )
            }
        }

        val stores = openStores(context)
        assertEquals(2, stores.hashes.count.first())
        val scanner = DedupScanner(files, stores.hashes)
        val scope = DedupScope(listOf("/sd"), setOf(MediaType.PHOTO))
        val result = scanner.scan(scope, AnalysisOptions())

        assertEquals("only the hidden file", 1, files.decodes)
        val shown = result.analysis.files.single { it.path == hidden.path }
        assertEquals(4032 to 3024, shown.width to shown.height)
        files.decodes = 0
        scanner.scan(scope, AnalysisOptions())
        assertEquals("its full size is saved now", 0, files.decodes)
    }

    /** Version 6 adds the journal of batch renames: sessions stay, and a rename started after the upgrade is kept. */
    @Test
    fun version5SessionsSurviveAndARenameIsRemembered() = runBlocking {
        createDatabase(5)
        val folder = RenameFolder(temp.newFolder())
        folder.add("a.jpg")

        val stores = openStores(context)
        assertEquals(null, stores.renames.last.first())
        val batch = folder.batch("a.jpg")
        BatchRenamer(stores.renames, WatchedRenameFiles()).start(batch, batch.plan(RenameFolder.rule("Trip")))

        assertEquals("Old", stores.sessions.load(1)!!.info.setup.name)
        assertEquals(listOf("/sd/DCIM/a.jpg", "/sd/DCIM/b.jpg"), stores.sessions.load(1)!!.items.map { it.path })
        assertEquals(1, stores.renames.last.first()!!.photos)
    }
}
