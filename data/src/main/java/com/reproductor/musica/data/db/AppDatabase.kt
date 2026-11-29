package com.reproductor.musica.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * =====================================================================
 * Base de datos local (Room) — listas creadas por el usuario
 * =====================================================================
 * Las canciones NO se guardan aquí (ya están en MediaStore). Solo se
 * guardan las listas y qué canciones (por id) contiene cada una.
 *
 * Tablas:
 *   playlists       (id, name)
 *   playlist_songs  (playlistId, songId, position)
 *
 * TIP: si agregás una columna o tabla, subí `version` y agregá una
 * Migration en DataModule.kt; si no, los datos se pierden al actualizar.
 */
@Database(
    entities = [PlaylistEntity::class, PlaylistSongEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
}

/** Fila de la tabla "playlists". */
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

/**
 * Fila de "playlist_songs": una canción dentro de una lista.
 * Al borrar la lista, sus filas se borran solas (CASCADE).
 */
@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [ForeignKey(
        entity = PlaylistEntity::class,
        parentColumns = ["id"],
        childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("playlistId")],
)
data class PlaylistSongEntity(
    val playlistId: Long,
    val songId: Long,
    /** Orden dentro de la lista (0, 1, 2...). */
    val position: Int,
)

/** Consultas SQL. Room genera el código que las ejecuta. */
@Dao
abstract class PlaylistDao {

    @Query("SELECT * FROM playlists ORDER BY name COLLATE NOCASE")
    abstract fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_songs ORDER BY playlistId, position")
    abstract fun observeAllEntries(): Flow<List<PlaylistSongEntity>>

    @Insert
    abstract suspend fun insertPlaylist(p: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    abstract suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    abstract suspend fun deletePlaylist(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_songs WHERE playlistId = :playlistId")
    abstract suspend fun maxPosition(playlistId: Long): Int

    /** IGNORE: si la canción ya está en la lista, no se duplica. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertEntry(entry: PlaylistSongEntity)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    abstract suspend fun removeEntry(playlistId: Long, songId: Long)

    /** Agrega varias canciones al final, en una sola transacción. */
    @Transaction
    open suspend fun appendSongs(playlistId: Long, songIds: List<Long>) {
        var pos = maxPosition(playlistId) + 1
        songIds.forEach { insertEntry(PlaylistSongEntity(playlistId, it, pos++)) }
    }
}
