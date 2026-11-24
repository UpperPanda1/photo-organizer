package org.rafee_m.photo.feature.organizer

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.card_open_chooser
import org.rafee_m.photo.feature.organizer.resources.card_open_failed

/**
 * Hands the file to an app the user picks ("Open with"), as its MediaStore entry with a read grant: no file path
 * leaves the app and no provider of our own is needed. A file MediaStore does not know, or no app for its type,
 * says so in a short message.
 */
@Composable
actual fun rememberOpenElsewhere(): (SessionItem) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chooserTitle = stringResource(Res.string.card_open_chooser)
    val failed = stringResource(Res.string.card_open_failed)
    return remember(context, scope, chooserTitle, failed) {
        val open: (SessionItem) -> Unit = { item ->
            scope.launch { context.openElsewhere(item.path, chooserTitle, failed) }
        }
        open
    }
}

/** Looks the file up off the main thread, then starts the chooser (or shows [failed]) on it. */
private suspend fun Context.openElsewhere(path: String, chooserTitle: String, failed: String) {
    val entry = withContext(Dispatchers.IO) { mediaStoreEntry(contentResolver, path) }
    withContext(Dispatchers.Main) {
        val opened = entry != null && try {
            val view = Intent(Intent.ACTION_VIEW)
                .setDataAndType(entry.uri, entry.mimeType)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // The chooser carries the grant on to the app picked (createChooser copies it).
            startActivity(Intent.createChooser(view, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
        if (!opened) Toast.makeText(this@openElsewhere, failed, Toast.LENGTH_SHORT).show()
    }
}
