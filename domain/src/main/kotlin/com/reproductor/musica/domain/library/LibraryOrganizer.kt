package com.reproductor.musica.domain.library

import com.reproductor.musica.domain.model.Album
import com.reproductor.musica.domain.model.Artist
import com.reproductor.musica.domain.model.Genre
import com.reproductor.musica.domain.model.Library
import com.reproductor.musica.domain.model.Song
import java.text.Collator
import java.util.Locale

/**
 * =====================================================================
 * LibraryOrganizer — organiza la música (servicio de DOMINIO)
 * =====================================================================
 * Recibe la lista plana de canciones y arma las formas de verlas:
 *  - todas ordenadas alfabéticamente
 *  - por disco/álbum (canciones en orden de pista)
 *  - por artista
 *  - por género
 *
 * Orden alfabético "a la española": ignora mayúsculas y acentos
 * ("Árbol" queda junto a "arena", no al final).
 *
 * TIP: para agregar otra vista (ej. por año o por carpeta), agregá un
 * campo a Library y agrupá aquí.
 */
object LibraryOrganizer {

    private val collator: Collator = Collator.getInstance(Locale("es")).apply {
        strength = Collator.PRIMARY
    }

    fun organize(rawSongs: List<Song>): Library {
        val songs = rawSongs.sortedWith(compareBy(collator) { it.title })

        val albums = songs.groupBy { it.albumId }.map { (id, list) ->
            val ordered = list.sortedWith(compareBy({ it.track }, { it.title }))
            Album(
                id = id,
                name = ordered.first().album,
                // El artista más frecuente (útil en recopilatorios).
                artist = ordered.groupingBy { it.artist }.eachCount().maxBy { it.value }.key,
                year = ordered.maxOf { it.year }, // 0 = desconocido → no se muestra
                artUri = ordered.first().artUri,
                songs = ordered,
            )
        }.sortedWith(compareBy(collator) { it.name })

        val artists = songs.groupBy { it.artist }.map { (name, list) ->
            Artist(name, list, albumCount = list.map { it.albumId }.distinct().size)
        }.sortedWith(compareBy(collator) { it.name })

        val genres = songs.groupBy { it.genre }
            .map { (name, list) -> Genre(name, list) }
            .sortedWith(compareBy(collator) { it.name })

        return Library(songs, albums, artists, genres)
    }
}
