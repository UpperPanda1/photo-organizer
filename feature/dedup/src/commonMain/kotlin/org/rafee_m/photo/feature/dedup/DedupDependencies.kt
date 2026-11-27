package org.rafee_m.photo.feature.dedup

import org.rafee_m.photo.core.data.DedupFiles
import org.rafee_m.photo.core.data.DedupScanner
import org.rafee_m.photo.core.data.DedupStore
import org.rafee_m.photo.core.data.FileOperations

/** What the Find Duplicates screens need from the app. `:app` creates one set per process and passes it in. */
class DedupDependencies(
    val store: DedupStore,
    val scanner: DedupScanner,
    /** For the last check before deleting (size, date, same file). */
    val files: DedupFiles,
    val fileOperations: FileOperations,
)
