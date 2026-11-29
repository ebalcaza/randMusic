package com.reproductor.musica.data.repository

import com.reproductor.musica.data.local.DsdDataSource
import com.reproductor.musica.data.local.MediaStoreDataSource
import com.reproductor.musica.domain.library.LibraryOrganizer
import com.reproductor.musica.domain.model.Library
import com.reproductor.musica.domain.model.Song
import com.reproductor.musica.domain.repository.MusicRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * =====================================================================
 * MediaStoreMusicRepository — implementación de [MusicRepository]
 * =====================================================================
 * Lee las canciones con [MediaStoreDataSource] y las organiza con
 * [LibraryOrganizer] (regla del dominio). El resultado queda en un
 * StateFlow (patrón OBSERVER): las pantallas se actualizan solas.
 */
class MediaStoreMusicRepository(
    private val dataSource: MediaStoreDataSource,
    private val dsdSource: DsdDataSource,
    /** Carpetas elegidas por el usuario (se leen de las preferencias en cada escaneo). */
    private val musicFolders: suspend () -> List<String>,
) : MusicRepository {

    // Patrón habitual en Kotlin: "_library" (con guion bajo) es la versión
    // MODIFICABLE y privada; "library" es la de SOLO LECTURA que ven los demás.
    // Así nadie de afuera puede cambiar la biblioteca por error.
    private val _library = MutableStateFlow(Library())
    override val library: StateFlow<Library> = _library.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    override val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    /** Evita dos escaneos simultáneos. */
    private val mutex = Mutex()

    /**
     * Escanea la memoria. Dispatchers.IO = hilo pensado para leer disco/base de
     * datos sin trabar la pantalla.
     */
    override suspend fun refresh() = mutex.withLock {
        withContext(Dispatchers.IO) {
            _isLoading.value = true
            try {
                val fromMediaStore = runCatching { dataSource.loadSongs() }
                    .onFailure { if (it !is SecurityException) throw it }
                    .getOrDefault(emptyList())
                // DSD de las carpetas elegidas. Si MediaStore ya tenía el mismo
                // archivo (mismo título + álbum + duración), no se repite.
                val known = fromMediaStore.map { dedupeKey(it) }.toHashSet()
                val fromFolders = dsdSource.loadFromFolders(musicFolders())
                    .filter { known.add(dedupeKey(it)) }
                _library.value = LibraryOrganizer.organize(fromMediaStore + fromFolders)
            } catch (e: SecurityException) {
                // Sin permiso de lectura: la biblioteca queda vacía hasta que se conceda.
                _library.value = Library()
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun dedupeKey(s: Song) = "${s.title}|${s.album}|${s.durationMs}"
}
