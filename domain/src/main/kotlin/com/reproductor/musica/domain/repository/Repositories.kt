package com.reproductor.musica.domain.repository

import com.reproductor.musica.domain.model.Library
import com.reproductor.musica.domain.model.Playlist
import com.reproductor.musica.domain.model.Settings
import com.reproductor.musica.domain.model.VideoLibrary
import com.reproductor.musica.domain.model.VisualizerMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * =====================================================================
 * Contratos de repositorios (patrón REPOSITORY)
 * =====================================================================
 * El dominio dice QUÉ datos necesita; la capa :data decide CÓMO
 * obtenerlos (MediaStore, Room, DataStore...). Esto es "Inversión de
 * Dependencias" (la D de SOLID): el dominio no conoce las tecnologías.
 *
 * TIP: para tests, se puede crear una implementación falsa en memoria
 * (ej. FakeMusicRepository) sin necesitar un teléfono.
 */

/** Biblioteca musical del teléfono. */
interface MusicRepository {
    /** Biblioteca actual; emite de nuevo cada vez que se vuelve a escanear. */
    val library: StateFlow<Library>

    /** true mientras se está leyendo la memoria. */
    val isLoading: StateFlow<Boolean>

    /** Vuelve a leer la memoria del teléfono. */
    suspend fun refresh()
}

/** Videos del teléfono (fix3). Misma idea que [MusicRepository]. */
interface VideoRepository {
    val videos: StateFlow<VideoLibrary>
    val isLoading: StateFlow<Boolean>
    suspend fun refresh()
}

/** Listas propias del usuario. */
interface PlaylistRepository {
    val playlists: Flow<List<Playlist>>
    suspend fun create(name: String): Long
    suspend fun rename(id: Long, name: String)
    suspend fun delete(id: Long)
    /** Agrega al final; si una canción ya estaba, no se duplica. */
    suspend fun addSongs(playlistId: Long, songIds: List<Long>)
    suspend fun removeSong(playlistId: Long, songId: Long)
}

/** Preferencias guardadas. */
interface SettingsRepository {
    val settings: Flow<Settings>
    suspend fun setTheme(key: String)
    /** Guarda los 5 colores del tema personalizado (ARGB) y lo activa. */
    suspend fun setCustomTheme(colors: List<Long>)
    /** Activa/desactiva los colores al azar en cada inicio. */
    suspend fun setRandomColorsOnStart(enabled: Boolean)
    suspend fun setVisualizer(mode: VisualizerMode)
    suspend fun setEqEnabled(enabled: Boolean)
    suspend fun setEqPreset(key: String)
    suspend fun setEqCustomLevels(levels: List<Int>)
    suspend fun setBassBoost(strength: Int)
    /** Amplificador de volumen en milibeles (0..Settings.MAX_LOUDNESS_GAIN). */
    suspend fun setLoudnessGain(gainMb: Int)
    /** Agrega una carpeta de música (URI del selector de carpetas). No duplica. */
    suspend fun addMusicFolder(uri: String)
    suspend fun removeMusicFolder(uri: String)
}
