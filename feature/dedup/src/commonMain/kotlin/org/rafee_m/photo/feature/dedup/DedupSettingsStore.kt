package org.rafee_m.photo.feature.dedup

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.rafee_m.photo.core.data.putOrRemove
import org.rafee_m.photo.core.data.recoverReadErrors

/** The Find Duplicates options in the app's shared settings file. Reads and writes happen off the main thread. */
class DedupSettingsStore(private val dataStore: DataStore<Preferences>) {
    /** The current options, then every change; the defaults while the file cannot be read. */
    val config: Flow<DedupConfig> = dataStore.data
        .recoverReadErrors()
        .map { it.toDedupConfig() }
        .distinctUntilChanged()

    suspend fun update(transform: (DedupConfig) -> DedupConfig) {
        dataStore.edit { preferences -> preferences.putDedupConfig(transform(preferences.toDedupConfig())) }
    }

    /** Back to the defaults; the app's other settings stay. */
    suspend fun reset() {
        dataStore.edit { it.putDedupConfig(DedupConfig()) }
    }
}

private val IncludeHidden = booleanPreferencesKey("dedup_include_hidden")
private val MinSize = longPreferencesKey("dedup_min_size_bytes")
private val FindSimilar = booleanPreferencesKey("dedup_find_similar")
private val FindEdited = booleanPreferencesKey("dedup_find_edited")
private val FindScene = booleanPreferencesKey("dedup_find_scene")
private val Rotations = booleanPreferencesKey("dedup_rotations")
private val Screenshots = stringPreferencesKey("dedup_screenshots")
private val Level = stringPreferencesKey("dedup_level")
private val SceneSpan = intPreferencesKey("dedup_scene_span_seconds")
private val PreferCameraFolder = booleanPreferencesKey("dedup_prefer_camera_folder")
private val FirstRule = stringPreferencesKey("dedup_first_rule")
private val SortSets = stringPreferencesKey("dedup_sort_sets")
private val SortInSet = stringPreferencesKey("dedup_sort_in_set")
private val MarkExact = booleanPreferencesKey("dedup_mark_exact_copies")
private val MarkSuggestions = booleanPreferencesKey("dedup_mark_suggestions")

/** Missing, unknown or out-of-choice values read as the default; a value of the wrong type: all defaults. */
internal fun Preferences.toDedupConfig(): DedupConfig = try {
    val d = DedupConfig()
    DedupConfig(
        includeHidden = this[IncludeHidden] ?: d.includeHidden,
        minSizeBytes = this[MinSize]?.takeIf { it in DedupLimits.minSizes } ?: d.minSizeBytes,
        findSimilar = this[FindSimilar] ?: d.findSimilar,
        findEdited = this[FindEdited] ?: d.findEdited,
        findScene = this[FindScene] ?: d.findScene,
        rotations = this[Rotations] ?: d.rotations,
        screenshots = enumOr(Screenshots, d.screenshots),
        level = enumOr(Level, d.level),
        sceneSpanSeconds = this[SceneSpan]?.takeIf { it in DedupLimits.sceneSpans } ?: d.sceneSpanSeconds,
        preferCameraFolder = this[PreferCameraFolder] ?: d.preferCameraFolder,
        firstRule = enumOr(FirstRule, d.firstRule),
        sortSets = enumOr(SortSets, d.sortSets),
        sortInSet = enumOr(SortInSet, d.sortInSet),
        markExactCopies = this[MarkExact] ?: d.markExactCopies,
        markSuggestions = this[MarkSuggestions] ?: d.markSuggestions,
    )
} catch (_: ClassCastException) {
    DedupConfig()
}

/** Only values that differ from their default are kept; the app's other settings are left alone. */
internal fun MutablePreferences.putDedupConfig(config: DedupConfig) {
    val d = DedupConfig()
    putOrRemove(IncludeHidden, config.includeHidden, d.includeHidden)
    putOrRemove(MinSize, config.minSizeBytes, d.minSizeBytes)
    putOrRemove(FindSimilar, config.findSimilar, d.findSimilar)
    putOrRemove(FindEdited, config.findEdited, d.findEdited)
    putOrRemove(FindScene, config.findScene, d.findScene)
    putOrRemove(Rotations, config.rotations, d.rotations)
    putOrRemove(Screenshots, config.screenshots.name, d.screenshots.name)
    putOrRemove(Level, config.level.name, d.level.name)
    putOrRemove(SceneSpan, config.sceneSpanSeconds, d.sceneSpanSeconds)
    putOrRemove(PreferCameraFolder, config.preferCameraFolder, d.preferCameraFolder)
    putOrRemove(FirstRule, config.firstRule.name, d.firstRule.name)
    putOrRemove(SortSets, config.sortSets.name, d.sortSets.name)
    putOrRemove(SortInSet, config.sortInSet.name, d.sortInSet.name)
    putOrRemove(MarkExact, config.markExactCopies, d.markExactCopies)
    putOrRemove(MarkSuggestions, config.markSuggestions, d.markSuggestions)
}

private inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, default: E): E =
    enumValues<E>().firstOrNull { it.name == this[key] } ?: default
