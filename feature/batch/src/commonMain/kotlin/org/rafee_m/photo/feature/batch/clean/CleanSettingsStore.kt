package org.rafee_m.photo.feature.batch.clean

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.core.data.editIfPossible
import org.rafee_m.photo.core.data.putOrRemove
import org.rafee_m.photo.core.data.recoverReadErrors
import org.rafee_m.photo.feature.batch.rename.FormKeys
import org.rafee_m.photo.feature.batch.rename.RenameForm
import org.rafee_m.photo.feature.batch.rename.enumOr
import org.rafee_m.photo.feature.batch.rename.putRenameForm
import org.rafee_m.photo.feature.batch.rename.toRenameForm

/**
 * The choices of the last clean, in the app's shared settings file, but not whether originals were replaced. Copies
 * go to [firstFolder] until another one is picked.
 */
class CleanSettingsStore(private val dataStore: DataStore<Preferences>, private val firstFolder: String) {
    suspend fun last(): Pair<CleanForm, RenameForm> {
        val stored = dataStore.data.recoverReadErrors().first()
        return stored.toCleanForm(firstFolder) to stored.toRenameForm(NameKeys, FirstCopyNames)
    }

    /** Remembers the choices: a clean with them began. */
    suspend fun used(form: CleanForm, names: RenameForm) = dataStore.editIfPossible {
        val d = CleanForm(folder = firstFolder)
        it.putOrRemove(What, form.what.name, d.what.name)
        it.putOrRemove(
            Kinds,
            form.kinds.mapTo(mutableSetOf()) { kind -> kind.name },
            d.kinds.map { k -> k.name }.toSet(),
        )
        it.putOrRemove(Video, form.hiddenVideo, d.hiddenVideo)
        it.putOrRemove(Place, form.place.name, d.place.name)
        it.putOrRemove(Folder, form.folder, d.folder)
        it.putOrRemove(Names, form.names.name, d.names.name)
        it.putOrRemove(KeepDate, form.keepDate, d.keepDate)
        it.putRenameForm(names, NameKeys, FirstCopyNames)
    }
}

private val What = stringPreferencesKey("clean_what")
private val Kinds = stringSetPreferencesKey("clean_kinds")
private val Video = booleanPreferencesKey("clean_hidden_video")
private val Place = stringPreferencesKey("clean_place")
private val Folder = stringPreferencesKey("clean_folder")
private val Names = stringPreferencesKey("clean_names")
private val KeepDate = booleanPreferencesKey("clean_keep_date")
private val NameKeys = FormKeys("clean_name")

/** Missing or unknown values read as the default; a value of the wrong type: all defaults. */
private fun Preferences.toCleanForm(firstFolder: String): CleanForm {
    val d = CleanForm(folder = firstFolder)
    return try {
        CleanForm(
            what = enumOr(What, d.what),
            kinds =
            this[Kinds]?.let { names -> MetadataKind.entries.filterTo(mutableSetOf()) { it.name in names } }
                ?: d.kinds,
            hiddenVideo = this[Video] ?: d.hiddenVideo,
            place = enumOr(Place, d.place),
            folder = this[Folder] ?: d.folder,
            names = enumOr(Names, d.names),
            keepDate = this[KeepDate] ?: d.keepDate,
        )
    } catch (_: ClassCastException) {
        d
    }
}
