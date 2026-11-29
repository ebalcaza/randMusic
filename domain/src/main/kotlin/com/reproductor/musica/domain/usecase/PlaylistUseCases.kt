package com.reproductor.musica.domain.usecase

import com.reproductor.musica.domain.model.PlaylistWithSongs
import com.reproductor.musica.domain.repository.MusicRepository
import com.reproductor.musica.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * =====================================================================
 * Casos de uso de las LISTAS DEL USUARIO
 * =====================================================================
 * Agrupados en [PlaylistUseCases] (patrón FACADE) para que el ViewModel
 * reciba un solo objeto en vez de seis.
 */

/**
 * Combina las listas guardadas con la biblioteca para entregar las
 * canciones completas. Si un archivo fue borrado del teléfono, se omite.
 */
class ObservePlaylistsUseCase(
    private val playlists: PlaylistRepository,
    private val music: MusicRepository,
) {
    operator fun invoke(): Flow<List<PlaylistWithSongs>> =
        combine(playlists.playlists, music.library) { lists, library ->
            lists.map { p ->
                PlaylistWithSongs(p.id, p.name, p.songIds.mapNotNull { library.songsById[it] })
            }
        }
}

/** Crea una lista. Regla: el nombre no puede quedar vacío. */
class CreatePlaylistUseCase(private val repo: PlaylistRepository) {
    suspend operator fun invoke(name: String): Long =
        repo.create(name.trim().ifEmpty { "Nueva lista" })
}

class RenamePlaylistUseCase(private val repo: PlaylistRepository) {
    suspend operator fun invoke(id: Long, name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) repo.rename(id, clean)
    }
}

class DeletePlaylistUseCase(private val repo: PlaylistRepository) {
    suspend operator fun invoke(id: Long) = repo.delete(id)
}

class AddSongsToPlaylistUseCase(private val repo: PlaylistRepository) {
    suspend operator fun invoke(playlistId: Long, songIds: List<Long>) {
        if (songIds.isNotEmpty()) repo.addSongs(playlistId, songIds.distinct())
    }
}

class RemoveSongFromPlaylistUseCase(private val repo: PlaylistRepository) {
    suspend operator fun invoke(playlistId: Long, songId: Long) = repo.removeSong(playlistId, songId)
}

/** Fachada con todos los casos de uso de listas. */
class PlaylistUseCases(
    val observe: ObservePlaylistsUseCase,
    val create: CreatePlaylistUseCase,
    val rename: RenamePlaylistUseCase,
    val delete: DeletePlaylistUseCase,
    val addSongs: AddSongsToPlaylistUseCase,
    val removeSong: RemoveSongFromPlaylistUseCase,
)
