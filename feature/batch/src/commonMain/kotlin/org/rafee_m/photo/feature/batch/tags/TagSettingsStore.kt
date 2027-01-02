package org.rafee_m.photo.feature.batch.tags

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.rafee_m.photo.core.batch.metadata.tagKey
import org.rafee_m.photo.core.data.editIfPossible
import org.rafee_m.photo.core.data.putOrRemove
import org.rafee_m.photo.core.data.recoverReadErrors
import org.rafee_m.photo.feature.batch.rename.ENTRY

/** The tags added lately and whether files keep their date, in the app's shared settings file. */
class TagSettingsStore(private val dataStore: DataStore<Preferences>) {
    private val data = dataStore.data.recoverReadErrors()

    /** Newest first. */
    val recent: Flow<List<String>> = data.map { it.toRecentTags() }.distinctUntilChanged()

    /** A form with no tags yet, and the other choices as they were. */
    suspend fun last(): TagForm = TagForm(keepDate = data.first().keepDate() ?: TagForm().keepDate)

    /** Remembers [added] tags and the other choices: a run with them began. */
    suspend fun used(added: List<String>, keepDate: Boolean) = dataStore.editIfPossible {
        it.putOrRemove(KeepDate, keepDate, TagForm().keepDate)
        val recent = (added + it.toRecentTags()).distinctBy { tag -> tag.tagKey() }.take(MAX_RECENT_TAGS)
        it.putOrRemove(Recent, recent.joinToString(ENTRY.toString()), "")
    }
}

/** More than the screen offers at once: typing finds the others. */
internal const val MAX_RECENT_TAGS = 60

private val Recent = stringPreferencesKey("tags_recent")
private val KeepDate = booleanPreferencesKey("tags_keep_date")

/** A value of the wrong type reads as none. */
private fun Preferences.toRecentTags(): List<String> = try {
    this[Recent].orEmpty().split(ENTRY).filter { it.isNotEmpty() }
} catch (_: ClassCastException) {
    emptyList()
}

private fun Preferences.keepDate(): Boolean? = try {
    this[KeepDate]
} catch (_: ClassCastException) {
    null
}
