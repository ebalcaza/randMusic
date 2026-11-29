package com.reproductor.musica.domain.usecase

import com.reproductor.musica.domain.model.Library
import com.reproductor.musica.domain.repository.MusicRepository
import com.reproductor.musica.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * =====================================================================
 * Casos de uso de la BIBLIOTECA (patrón USE CASE / INTERACTOR)
 * =====================================================================
 * Cada caso de uso es UNA acción de la app, con un único método
 * `invoke` (se llama como función: `refreshLibrary()`).
 * Ventaja: los ViewModels quedan cortos y cada regla tiene un solo lugar.
 */

/** Observa la biblioteca organizada (canciones, álbumes, artistas, géneros). */
class ObserveLibraryUseCase(private val repo: MusicRepository) {
    operator fun invoke(): StateFlow<Library> = repo.library
    fun isLoading(): StateFlow<Boolean> = repo.isLoading
}

/** Vuelve a leer la música del teléfono. */
class RefreshLibraryUseCase(private val repo: MusicRepository) {
    suspend operator fun invoke() = repo.refresh()
}

// ---------------------------------------------------------------------
// Carpetas de música elegidas por el usuario (para archivos DSD, que
// Android no indexa). Al agregar o quitar una, se vuelve a escanear.
// ---------------------------------------------------------------------

/** Observa las carpetas elegidas. */
class ObserveMusicFoldersUseCase(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<List<String>> = settings.settings.map { it.musicFolders }.distinctUntilChanged()
}

/** Agrega una carpeta y vuelve a escanear. */
class AddMusicFolderUseCase(private val settings: SettingsRepository, private val music: MusicRepository) {
    suspend operator fun invoke(uri: String) {
        settings.addMusicFolder(uri)
        music.refresh()
    }
}

/** Quita una carpeta y vuelve a escanear. */
class RemoveMusicFolderUseCase(private val settings: SettingsRepository, private val music: MusicRepository) {
    suspend operator fun invoke(uri: String) {
        settings.removeMusicFolder(uri)
        music.refresh()
    }
}

/** Fachada: los 3 casos de uso de carpetas juntos. */
class MusicFolderUseCases(
    val observe: ObserveMusicFoldersUseCase,
    val add: AddMusicFolderUseCase,
    val remove: RemoveMusicFolderUseCase,
)
