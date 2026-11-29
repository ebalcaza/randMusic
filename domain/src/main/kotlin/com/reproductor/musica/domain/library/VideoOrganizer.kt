package com.reproductor.musica.domain.library

import com.reproductor.musica.domain.model.Video
import com.reproductor.musica.domain.model.VideoFolder
import com.reproductor.musica.domain.model.VideoLibrary
import java.text.Collator
import java.util.Locale

/**
 * =====================================================================
 * VideoOrganizer — organiza los videos (servicio de DOMINIO, fix3)
 * =====================================================================
 *  - Todos: orden alfabético "a la española" (como las canciones).
 *  - Por carpeta: carpetas A-Z; dentro de cada una, los MÁS NUEVOS
 *    primero (así la carpeta "Camera" muestra arriba lo último grabado).
 *
 * TIP: para cambiar el orden dentro de una carpeta, editá el sortedWith
 * de [organize].
 */
object VideoOrganizer {

    private val collator: Collator = Collator.getInstance(Locale("es")).apply {
        strength = Collator.PRIMARY
    }

    fun organize(raw: List<Video>): VideoLibrary {
        val videos = raw.sortedWith(compareBy(collator) { it.title })
        val folders = raw.groupBy { it.folder }
            .map { (name, list) ->
                VideoFolder(name, list.sortedWith(compareByDescending<Video> { it.dateAddedSec }.thenBy(collator) { it.title }))
            }
            .sortedWith(compareBy(collator) { it.name })
        return VideoLibrary(videos, folders)
    }

    /** Siguiente velocidad de la lista (después de la última vuelve a la primera). */
    fun nextSpeed(current: Float, speeds: List<Float>): Float {
        val i = speeds.indexOfFirst { kotlin.math.abs(it - current) < 0.01f }
        return speeds[(i + 1).mod(speeds.size)]
    }
}
