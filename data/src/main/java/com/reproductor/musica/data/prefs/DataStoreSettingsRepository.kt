package com.reproductor.musica.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reproductor.musica.domain.model.Settings
import com.reproductor.musica.domain.model.VisualizerMode
import com.reproductor.musica.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Archivo de preferencias "ajustes" (DataStore). */
private val Context.dataStore by preferencesDataStore(name = "ajustes")

/**
 * =====================================================================
 * DataStoreSettingsRepository — implementación de [SettingsRepository]
 * =====================================================================
 * Guarda las preferencias con Jetpack DataStore (sobreviven al cerrar
 * la app).
 *
 * TIP: para guardar una preferencia nueva:
 *   1) agregá el campo en domain/model/Settings.kt
 *   2) agregá el método en la interfaz SettingsRepository
 *   3) agregá una Key aquí, leela en `settings` e implementá el setter.
 */
class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val VISUALIZER = stringPreferencesKey("visualizer")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_CUSTOM = stringPreferencesKey("eq_custom")
        val BASS = intPreferencesKey("bass_boost")
        val LOUDNESS = intPreferencesKey("loudness_gain")
        /** "FF0B0F0D,FF161B18,..." (hexadecimal ARGB separado por comas). */
        val CUSTOM_COLORS = stringPreferencesKey("custom_colors")
        val RANDOM_COLORS = booleanPreferencesKey("random_colors_on_start")
        /** URIs de carpetas elegidas (para encontrar archivos DSD). */
        val MUSIC_FOLDERS = stringSetPreferencesKey("music_folders")
    }

    override val settings: Flow<Settings> = context.dataStore.data.map { p -> p.toSettings() }

    /** Mapper: preferencias crudas → modelo del dominio (con valores por defecto). */
    private fun Preferences.toSettings(): Settings {
        val defaults = Settings()
        return Settings(
            themeKey = this[Keys.THEME] ?: defaults.themeKey,
            customColors = this[Keys.CUSTOM_COLORS]
                ?.split(",")?.mapNotNull { it.trim().toLongOrNull(16) }
                ?: defaults.customColors,
            randomColorsOnStart = this[Keys.RANDOM_COLORS] ?: defaults.randomColorsOnStart,
            visualizerMode = this[Keys.VISUALIZER]
                ?.let { runCatching { VisualizerMode.valueOf(it) }.getOrNull() }
                ?: defaults.visualizerMode,
            eqEnabled = this[Keys.EQ_ENABLED] ?: defaults.eqEnabled,
            eqPresetKey = this[Keys.EQ_PRESET] ?: defaults.eqPresetKey,
            eqCustomLevels = this[Keys.EQ_CUSTOM]
                ?.split(",")?.mapNotNull { it.trim().toIntOrNull() }
                ?: defaults.eqCustomLevels,
            bassBoost = this[Keys.BASS] ?: defaults.bassBoost,
            loudnessGain = this[Keys.LOUDNESS] ?: defaults.loudnessGain,
            musicFolders = this[Keys.MUSIC_FOLDERS]?.sorted() ?: defaults.musicFolders,
        )
    }

    override suspend fun setTheme(key: String) { context.dataStore.edit { it[Keys.THEME] = key } }
    override suspend fun setCustomTheme(colors: List<Long>) {
        context.dataStore.edit {
            it[Keys.CUSTOM_COLORS] = colors.joinToString(",") { c -> java.lang.Long.toHexString(c and 0xFFFFFFFFL) }
            it[Keys.THEME] = Settings.CUSTOM_THEME
        }
    }
    override suspend fun setRandomColorsOnStart(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RANDOM_COLORS] = enabled }
    }
    override suspend fun setVisualizer(mode: VisualizerMode) { context.dataStore.edit { it[Keys.VISUALIZER] = mode.name } }
    override suspend fun setEqEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.EQ_ENABLED] = enabled } }
    override suspend fun setEqPreset(key: String) { context.dataStore.edit { it[Keys.EQ_PRESET] = key } }
    override suspend fun setEqCustomLevels(levels: List<Int>) {
        context.dataStore.edit { it[Keys.EQ_CUSTOM] = levels.joinToString(",") }
    }
    override suspend fun setBassBoost(strength: Int) { context.dataStore.edit { it[Keys.BASS] = strength } }
    override suspend fun setLoudnessGain(gainMb: Int) {
        context.dataStore.edit { it[Keys.LOUDNESS] = gainMb.coerceIn(0, Settings.MAX_LOUDNESS_GAIN) }
    }
    override suspend fun addMusicFolder(uri: String) {
        context.dataStore.edit { it[Keys.MUSIC_FOLDERS] = it[Keys.MUSIC_FOLDERS].orEmpty() + uri }
    }
    override suspend fun removeMusicFolder(uri: String) {
        context.dataStore.edit { it[Keys.MUSIC_FOLDERS] = it[Keys.MUSIC_FOLDERS].orEmpty() - uri }
    }
}
