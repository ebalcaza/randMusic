package com.reproductor.musica.data.local

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.reproductor.musica.domain.audio.dsd.DsdParser
import com.reproductor.musica.domain.model.Song

/**
 * =====================================================================
 * MediaStoreDataSource — lee la música guardada en el teléfono
 * =====================================================================
 * Android mantiene una base de datos llamada "MediaStore" con todos los
 * archivos multimedia (memoria interna y tarjeta SD). En vez de recorrer
 * carpetas a mano, le preguntamos a MediaStore: es rápido y ya trae
 * título, artista, álbum, duración, año, género...
 *
 * Patrón ADAPTER: convierte filas de un Cursor de Android en objetos
 * [Song] del dominio.
 *
 * Formatos: MediaStore indexa todos los audios (mp3, wav, flac, ogg,
 * m4a, aac, opus, amr...) y ExoPlayer los reproduce. FLAC incluido
 * (hasta 24 bits / 192 kHz). Los DSD (.dsf/.dff) casi nunca aparecen
 * acá: se buscan en las carpetas elegidas con [DsdDataSource].
 *
 * TIP: para ignorar audios cortos (tonos, notas de voz) cambiá
 * [MIN_DURATION_MS]. Para limitar a ciertas carpetas, agregá una
 * condición con MediaStore.Audio.Media.RELATIVE_PATH en `selection`.
 */
class MediaStoreDataSource(
    private val context: Context,
    private val dsd: DsdDataSource,
) {

    companion object {
        /** Se ignoran audios de menos de 10 segundos. */
        const val MIN_DURATION_MS = 10_000L

        /** Dirección base de las portadas de discos de Android. */
        private val ALBUM_ART_BASE: Uri = Uri.parse("content://media/external/audio/albumart")
    }

    /** Devuelve todas las canciones. Llamar desde Dispatchers.IO (puede tardar). */
    fun loadSongs(): List<Song> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            // La columna GENRE existe desde Android 11 (API 30).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) add(MediaStore.Audio.Media.GENRE)
        }.toTypedArray()

        // Solo archivos marcados como música y con duración mínima.
        // Los DSD entran siempre: MediaStore no sabe leerlos (duración 0, no "música").
        val name = MediaStore.Audio.Media.DISPLAY_NAME
        val selection = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?)" +
            " OR $name LIKE '%.dsf' OR $name LIKE '%.dff'"
        val args = arrayOf(MIN_DURATION_MS.toString())

        // En Android 10 o menor, el género está en otra tabla.
        val legacyGenres = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) loadLegacyGenres() else emptyMap()

        val songs = mutableListOf<Song>()
        context.contentResolver.query(collection, projection, selection, args, null)?.use { c ->
            val cols = Columns(c)
            while (c.moveToNext()) {
                val song = c.toSong(cols, collection, legacyGenres)
                val fileName = c.getString(cols.name).orEmpty()
                if (DsdParser.isDsdFileName(fileName)) {
                    // DSD: se leen duración y etiquetas del archivo (si no se puede, se omite).
                    dsd.enrich(song, fileName)?.let { songs += it }
                } else {
                    songs += song
                }
            }
        }
        return songs
    }

    /** Índices de columnas (se calculan una sola vez por consulta). */
    private class Columns(c: Cursor) {
        val id = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val title = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val album = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val albumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val duration = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val year = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
        val track = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
        val mime = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
        val name = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
        val genre = c.getColumnIndex("genre") // -1 si no existe (Android < 11)
    }

    /** Adapter: fila del Cursor → Song del dominio. */
    private fun Cursor.toSong(col: Columns, collection: Uri, legacyGenres: Map<Long, String>): Song {
        val id = getLong(col.id)
        val albumId = getLong(col.albumId)
        val genre = if (col.genre >= 0) getString(col.genre) else legacyGenres[id]
        return Song(
            id = id,
            uri = ContentUris.withAppendedId(collection, id).toString(),
            title = getString(col.title).cleanOrUnknown(),
            artist = getString(col.artist).cleanOrUnknown(),
            album = getString(col.album).cleanOrUnknown(),
            albumId = albumId,
            genre = genre.cleanOrUnknown(),
            durationMs = getLong(col.duration),
            year = getInt(col.year),
            // TRACK puede venir como 1003 (disco 1, pista 3): nos quedamos con la pista.
            track = getInt(col.track) % 1000,
            artUri = ContentUris.withAppendedId(ALBUM_ART_BASE, albumId).toString(),
            mimeType = getString(col.mime) ?: "",
        )
    }

    /** Android 10 o menor: mapa idCanción → género recorriendo la tabla de géneros. */
    @Suppress("DEPRECATION")
    private fun loadLegacyGenres(): Map<Long, String> {
        val result = HashMap<Long, String>()
        val proj = arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME)
        context.contentResolver.query(MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI, proj, null, null, null)
            ?.use { g ->
                while (g.moveToNext()) {
                    val genreId = g.getLong(0)
                    val name = g.getString(1) ?: continue
                    val members = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                    context.contentResolver.query(
                        members, arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID), null, null, null
                    )?.use { m -> while (m.moveToNext()) result[m.getLong(0)] = name }
                }
            }
        return result
    }

    /** Limpia textos vacíos o el "<unknown>" que pone Android. */
    private fun String?.cleanOrUnknown(): String =
        if (isNullOrBlank() || this == "<unknown>") Song.UNKNOWN else trim()
}
