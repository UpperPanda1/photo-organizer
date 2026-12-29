package org.rafee_m.photo.feature.batch.rename

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.rafee_m.photo.core.batch.RenameOrder
import org.rafee_m.photo.core.batch.Replacement
import org.rafee_m.photo.core.data.editIfPossible
import org.rafee_m.photo.core.data.putOrRemove
import org.rafee_m.photo.core.data.recoverReadErrors

/** The last rename's choices and the patterns used lately, in the app's shared settings file. */
class RenameSettingsStore(private val dataStore: DataStore<Preferences>) {
    private val data = dataStore.data.recoverReadErrors()

    /** The patterns of the last renames, newest first. */
    val recent: Flow<List<String>> = data.map { it.toRecentPatterns() }.distinctUntilChanged()

    /**
     * Choices made but not used for a rename yet, for as long as the app runs: whoever goes back to pick other photos
     * finds them again. Not stored: that would be a write for each character typed. Use from the main thread.
     */
    var unused: RenameForm? = null

    /** The choices not used yet, else what the last rename was made with; the defaults before the first. */
    suspend fun last(): RenameForm = unused ?: data.first().toRenameForm()

    /** Remembers [form]: a rename with it began. A full phone forgets it; the rename goes on. */
    suspend fun used(form: RenameForm) {
        dataStore.editIfPossible {
            it.putRenameForm(form)
            it.putRecentPattern(form.pattern)
        }
    }
}

internal const val MAX_RECENT = 6

private val Pattern = stringPreferencesKey("rename_pattern")
private val Recent = stringPreferencesKey("rename_recent")
private val Replacements = stringPreferencesKey("rename_replacements")
private val By = stringPreferencesKey("rename_order")
private val Ascending = booleanPreferencesKey("rename_ascending")
private val ByFolder = booleanPreferencesKey("rename_by_folder")
private val Restart = stringPreferencesKey("rename_restart")
private val Case = stringPreferencesKey("rename_letter_case")
private val WithoutDate = stringPreferencesKey("rename_no_date")
private val SameName = stringPreferencesKey("rename_same_name")
private val LowercaseExtension = booleanPreferencesKey("rename_lowercase_extension")

/** Between stored entries and the fields of one: control characters no keyboard types. */
private const val ENTRY = '\u0000'
private const val FIELD = '\u0001'
private const val REPLACEMENT_FIELDS = 3
private const val IGNORE_CASE = "i"

/** Missing or unknown values read as the default; a value of the wrong type: all defaults. */
internal fun Preferences.toRenameForm(): RenameForm = try {
    val d = RenameForm()
    RenameForm(
        pattern = this[Pattern] ?: d.pattern,
        replacements = this[Replacements].orEmpty().split(ENTRY).mapNotNull(::toReplacement),
        order = RenameOrder(
            by = enumOr(By, d.order.by),
            ascending = this[Ascending] ?: d.order.ascending,
            byFolder = this[ByFolder] ?: d.order.byFolder,
        ),
        restart = enumOr(Restart, d.restart),
        letterCase = enumOr(Case, d.letterCase),
        noDate = enumOr(WithoutDate, d.noDate),
        sameName = enumOr(SameName, d.sameName),
        lowercaseExtension = this[LowercaseExtension] ?: d.lowercaseExtension,
    )
} catch (_: ClassCastException) {
    RenameForm()
}

internal fun MutablePreferences.putRenameForm(form: RenameForm) {
    val d = RenameForm()
    val replacements = form.replacements.filter { it.find.isNotEmpty() }.joinToString(ENTRY.toString()) {
        listOf(it.find, it.with, if (it.ignoreCase) IGNORE_CASE else "").joinToString(FIELD.toString())
    }
    putOrRemove(Pattern, form.pattern, d.pattern)
    putOrRemove(Replacements, replacements, "")
    putOrRemove(By, form.order.by.name, d.order.by.name)
    putOrRemove(Ascending, form.order.ascending, d.order.ascending)
    putOrRemove(ByFolder, form.order.byFolder, d.order.byFolder)
    putOrRemove(Restart, form.restart.name, d.restart.name)
    putOrRemove(Case, form.letterCase.name, d.letterCase.name)
    putOrRemove(WithoutDate, form.noDate.name, d.noDate.name)
    putOrRemove(SameName, form.sameName.name, d.sameName.name)
    putOrRemove(LowercaseExtension, form.lowercaseExtension, d.lowercaseExtension)
}

internal fun Preferences.toRecentPatterns(): List<String> = try {
    this[Recent].orEmpty().split(ENTRY).filter { it.isNotEmpty() }
} catch (_: ClassCastException) {
    emptyList()
}

internal fun MutablePreferences.putRecentPattern(pattern: String) {
    this[Recent] = (listOf(pattern) + toRecentPatterns()).distinct().take(MAX_RECENT).joinToString(ENTRY.toString())
}

private fun toReplacement(text: String): Replacement? =
    text.split(FIELD).takeIf { it.size == REPLACEMENT_FIELDS && it.first().isNotEmpty() }
        ?.let { (find, with, flags) -> Replacement(find, with, ignoreCase = flags == IGNORE_CASE) }

private inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, default: E): E =
    enumValues<E>().firstOrNull { it.name == this[key] } ?: default
