package com.reproductor.musica.domain.model

/**
 * =====================================================================
 * Modelos de música (capa DOMINIO)
 * =====================================================================
 * Clases simples e inmutables. No dependen de Android: las direcciones
 * de archivos e imágenes se guardan como String ("content://...").
 * Patrón: "Entidades" de Clean Architecture.
 */

/**
 * Una canción del teléfono.
 *
 * @property id         id único (el de MediaStore en Android).
 * @property uri        dirección del archivo para reproducirlo.
 * @property title      nombre de la canción.
 * @property artist     banda o artista creador.
 * @property album      nombre del disco.
 * @property albumId    id del disco (agrupa canciones y ubica la portada).
 * @property genre      género musical ([UNKNOWN] si el archivo no lo trae).
 * @property durationMs duración en milisegundos.
 * @property year       año de publicación (0 = desconocido).
 * @property track      número de pista en el disco (0 = desconocido).
 * @property artUri     dirección de la portada (puede no existir la imagen).
 * @property mimeType   formato: audio/mpeg (mp3), audio/x-wav (wav), audio/flac...
 */
data class Song(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val genre: String,
    val durationMs: Long,
    val year: Int,
    val track: Int,
    val artUri: String,
    val mimeType: String,
) {
    companion object {
        /** Texto para datos que faltan en las etiquetas del archivo. */
        const val UNKNOWN = "Desconocido"
    }
}

/**
 * Un disco/álbum.
 * @property year 0 si ninguna canción trae año → la interfaz NO lo muestra.
 */
data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val year: Int,
    val artUri: String,
    val songs: List<Song>,
)

/** Un artista con todas sus canciones. */
data class Artist(
    val name: String,
    val songs: List<Song>,
    val albumCount: Int,
)

/** Un género con sus canciones. */
data class Genre(
    val name: String,
    val songs: List<Song>,
)

/**
 * Lista creada por el usuario, tal como se guarda.
 * @property songIds ids de canciones en el orden elegido.
 */
data class Playlist(
    val id: Long,
    val name: String,
    val songIds: List<Long>,
)

/**
 * Lista del usuario con sus canciones ya resueltas (las que existen
 * todavía en el teléfono; si un archivo se borró, simplemente no aparece).
 */
data class PlaylistWithSongs(
    val id: Long,
    val name: String,
    val songs: List<Song>,
)

/** Toda la biblioteca organizada de las distintas formas pedidas. */
data class Library(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val genres: List<Genre> = emptyList(),
) {
    /** Búsqueda rápida de canción por id (usada por las listas propias). */
    val songsById: Map<Long, Song> by lazy { songs.associateBy { it.id } }
}
