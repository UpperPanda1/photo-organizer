package org.rafee_m.photo.feature.batch

import org.rafee_m.photo.core.data.BatchCleaner
import org.rafee_m.photo.core.data.BatchRenamer
import org.rafee_m.photo.core.data.MetadataFiles
import org.rafee_m.photo.core.data.RenameLibrary
import org.rafee_m.photo.feature.batch.clean.CleanSettingsStore
import org.rafee_m.photo.feature.batch.rename.RenameSettingsStore

/** What the batch tools' screens need from the app. `:app` creates one set per process and passes it in. */
class BatchDependencies(
    val library: RenameLibrary,
    /** One per process, so two screens can never rename at once. */
    val renamer: BatchRenamer,
    val settings: RenameSettingsStore,
    /** On Android 11 a gallery's favourites lose their star when renamed (its index does not follow). */
    val losesFavourites: Boolean,
    val clean: CleanDependencies,
)

/** For removing metadata. */
class CleanDependencies(
    /** What photos hold besides the picture. */
    val files: MetadataFiles,
    /** One per process, so two runs can never meet. */
    val cleaner: BatchCleaner,
    val settings: CleanSettingsStore,
)
