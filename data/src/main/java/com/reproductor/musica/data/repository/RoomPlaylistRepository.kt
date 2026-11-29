package com.reproductor.musica.data.repository

import com.reproductor.musica.data.db.PlaylistDao
import com.reproductor.musica.data.db.PlaylistEntity
import com.reproductor.musica.data.db.PlaylistSongEntity
import com.reproductor.musica.domain.model.Playlist
import com.reproductor.musica.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * =====================================================================
 * RoomPlaylistRepository — implementación de [PlaylistRepository]
 * =====================================================================
 * Traduce entre las tablas de Room y el modelo [Playlist] del dominio
 * (patrón MAPPER). Nadie fuera de :data sabe que existe Room.
 *
 * TIP: para permitir reordenar canciones (arrastrar), agregá en el DAO
 * una consulta que actualice `position`, y un método aquí + en la interfaz.
 */
class RoomPlaylistRepository(private val dao: PlaylistDao) : PlaylistRepository {

    /**
     * Listas con sus canciones. Room guarda las listas y las canciones de cada
     * lista en DOS tablas; `combine` junta ambas y vuelve a emitir cada vez que
     * cualquiera de las dos cambia (crear, renombrar, agregar, quitar…).
     */
    override val playlists: Flow<List<Playlist>> =
        combine(dao.observePlaylists(), dao.observeAllEntries()) { lists, entries ->
            val byList = entries.groupBy { it.playlistId }
            lists.map { it.toDomain(byList[it.id].orEmpty()) }
        }

    // Cada operación es una consulta del DAO (ver db/AppDatabase.kt).
    override suspend fun create(name: String): Long = dao.insertPlaylist(PlaylistEntity(name = name))
    override suspend fun rename(id: Long, name: String) = dao.rename(id, name)
    override suspend fun delete(id: Long) = dao.deletePlaylist(id)
    override suspend fun addSongs(playlistId: Long, songIds: List<Long>) = dao.appendSongs(playlistId, songIds)
    override suspend fun removeSong(playlistId: Long, songId: Long) = dao.removeEntry(playlistId, songId)
}

/** Mapper: entidad de la BD → modelo del dominio. */
private fun PlaylistEntity.toDomain(entries: List<PlaylistSongEntity>) = Playlist(
    id = id,
    name = name,
    songIds = entries.sortedBy { it.position }.map { it.songId },
)
