package org.rafee_m.photo

import android.app.Application
import kotlinx.coroutines.MainScope
import org.rafee_m.photo.core.data.AndroidMediaLibrary
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.SessionStore
import org.rafee_m.photo.feature.organizer.OrganizerDependencies

/**
 * Holds the objects that must exist once per process. Everything is created on first use, so starting the app
 * does not open the database.
 */
class PhotoApp : Application() {
    /** Lives as long as the process; saves started here finish even after their screen is gone. */
    private val appScope = MainScope()

    private val organizerLazy = lazy {
        val store = SessionStore(this)
        OrganizerDependencies(store, AndroidMediaLibrary(this), LiveSessions(store, appScope))
    }
    val organizer: OrganizerDependencies by organizerLazy

    /** Saves open sessions now (the app is going to the background). Does nothing if none was ever opened. */
    fun saveOpenSessions() {
        if (organizerLazy.isInitialized()) organizer.liveSessions.flushAll()
    }
}
