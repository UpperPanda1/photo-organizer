package org.rafee_m.photo.feature.organizer

import org.rafee_m.photo.core.data.FileOperations
import org.rafee_m.photo.core.data.FolderStore
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.SessionStore

/** What the organizer screens need from the app. `:app` creates one set per process and passes it in. */
class OrganizerDependencies(
    val store: SessionStore,
    val folders: FolderStore,
    val library: MediaLibrary,
    val liveSessions: LiveSessions,
    val files: FileOperations,
)
