package org.rafee_m.photo.core.data

import android.content.Context
import android.media.MediaScannerConnection
import java.io.File

private const val VOLUMES = "/storage/"

/**
 * Whether the whole volume [file] is on is gone (an SD card taken out): Android mounts each volume at
 * `/storage/<name>` and takes that folder away with the volume.
 */
internal fun storageGone(file: File): Boolean {
    val path = file.absolutePath
    if (!path.startsWith(VOLUMES)) return false
    return !File(VOLUMES, path.removePrefix(VOLUMES).substringBefore('/')).exists()
}

/** Has the system look at [paths] again (gone or new), for its media index. No [context], in tests: does nothing. */
internal fun announceToGalleries(context: Context?, paths: Collection<String>) {
    if (context != null && paths.isNotEmpty()) {
        MediaScannerConnection.scanFile(context, paths.toTypedArray(), null, null)
    }
}
