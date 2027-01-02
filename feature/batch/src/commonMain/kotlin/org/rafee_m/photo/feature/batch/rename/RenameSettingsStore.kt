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

private val Recent = stringPreferencesKey("rename_recent")

/** Where one set of rename choices is stored: that of the rename tool, or that of the names of cleaned copies. */
internal class FormKeys(prefix: String) {
    val pattern = stringPreferencesKey("${prefix}_pattern")
    val replacements = stringPreferencesKey("${prefix}_replacements")
    val by = stringPreferencesKey("${prefix}_order")
    val ascending = booleanPreferencesKey("${prefix}_ascending")
    val byFolder = booleanPreferencesKey("${prefix}_by_folder")
    val restart = stringPreferencesKey("${prefix}_restart")
    val case = stringPreferencesKey("${prefix}_letter_case")
    val withoutDate = stringPreferencesKey("${prefix}_no_date")
    val sameName = stringPreferencesKey("${prefix}_same_name")
    val lowercaseExtension = booleanPreferencesKey("${prefix}_lowercase_extension")
}

private val RenameKeys = FormKeys("rename")

/** Between stored entries and the fields of one: control characters no keyboard types. */
internal const val ENTRY = '\u0000'
private const val FIELD = '\u0001'
private const val REPLACEMENT_FIELDS = 3
private const val IGNORE_CASE = "i"

/** Missing or unknown values read as those of [default]; a value of the wrong type: all of them. */
internal fun Preferences.toRenameForm(
    keys: FormKeys = RenameKeys,
    default: RenameForm = RenameForm(),
): RenameForm = try {
    RenameForm(
        pattern = this[keys.pattern] ?: default.pattern,
        replacements = this[keys.replacements].orEmpty().split(ENTRY).mapNotNull(::toReplacement),
        order = RenameOrder(
            by = enumOr(keys.by, default.order.by),
            ascending = this[keys.ascending] ?: default.order.ascending,
            byFolder = this[keys.byFolder] ?: default.order.byFolder,
        ),
        restart = enumOr(keys.restart, default.restart),
        letterCase = enumOr(keys.case, default.letterCase),
        noDate = enumOr(keys.withoutDate, default.noDate),
        sameName = enumOr(keys.sameName, default.sameName),
        lowercaseExtension = this[keys.lowercaseExtension] ?: default.lowercaseExtension,
    )
} catch (_: ClassCastException) {
    default
}

internal fun MutablePreferences.putRenameForm(
    form: RenameForm,
    keys: FormKeys = RenameKeys,
    default: RenameForm = RenameForm(),
) {
    val replacements = form.replacements.filter { it.find.isNotEmpty() }.joinToString(ENTRY.toString()) {
        listOf(it.find, it.with, if (it.ignoreCase) IGNORE_CASE else "").joinToString(FIELD.toString())
    }
    putOrRemove(keys.pattern, form.pattern, default.pattern)
    putOrRemove(keys.replacements, replacements, "")
    putOrRemove(keys.by, form.order.by.name, default.order.by.name)
    putOrRemove(keys.ascending, form.order.ascending, default.order.ascending)
    putOrRemove(keys.byFolder, form.order.byFolder, default.order.byFolder)
    putOrRemove(keys.restart, form.restart.name, default.restart.name)
    putOrRemove(keys.case, form.letterCase.name, default.letterCase.name)
    putOrRemove(keys.withoutDate, form.noDate.name, default.noDate.name)
    putOrRemove(keys.sameName, form.sameName.name, default.sameName.name)
    putOrRemove(keys.lowercaseExtension, form.lowercaseExtension, default.lowercaseExtension)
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

internal inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, default: E): E =
    enumValues<E>().firstOrNull { it.name == this[key] } ?: default
