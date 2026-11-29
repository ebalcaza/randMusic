package com.reproductor.musica.domain.model

/**
 * =====================================================================
 * Modelos de VIDEO (capa DOMINIO) — agregado en fix3
 * =====================================================================
 * Igual que [Song]: clases inmutables sin Android. Las direcciones son
 * String ("content://media/external/video/media/123").
 */

/**
 * Un video del teléfono.
 *
 * @property id         id de MediaStore.
 * @property uri        dirección del archivo para reproducirlo.
 * @property title      nombre (título del archivo o nombre sin extensión).
 * @property folder     carpeta donde está (ej. "Camera", "WhatsApp Video").
 * @property durationMs duración en milisegundos (0 = desconocida).
 * @property width      ancho en píxeles (0 = desconocido).
 * @property height     alto en píxeles (0 = desconocido).
 * @property sizeBytes  peso del archivo.
 * @property dateAddedSec fecha en que se agregó (segundos desde 1970).
 * @property mimeType   formato: video/mp4, video/x-matroska (mkv), video/webm...
 */
data class Video(
    val id: Long,
    val uri: String,
    val title: String,
    val folder: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val mimeType: String,
) {
    /** Texto corto de la resolución: "1080p", "720p", "4K"... ("" si no se sabe). */
    val qualityLabel: String
        get() {
            val short = minOf(width, height)
            return when {
                short <= 0 -> ""
                short >= 2160 -> "4K"
                short >= 1440 -> "1440p"
                else -> "${short}p"
            }
        }

    companion object {
        /** Carpeta para videos sin carpeta conocida. */
        const val UNKNOWN_FOLDER = "Otros"
    }
}

/** Una carpeta con sus videos (los más nuevos primero). */
data class VideoFolder(
    val name: String,
    val videos: List<Video>,
)

/**
 * Todos los videos organizados.
 * @property videos  orden alfabético (ignora mayúsculas y acentos).
 * @property folders carpetas en orden alfabético.
 */
data class VideoLibrary(
    val videos: List<Video> = emptyList(),
    val folders: List<VideoFolder> = emptyList(),
)

/**
 * Foto instantánea del reproductor de video (la observa la pantalla).
 *
 * @property current      video actual (null = nada cargado).
 * @property videoWidth   ancho real que informa el decodificador (para la proporción).
 * @property videoHeight  alto real.
 * @property pixelRatio   proporción de cada píxel (casi siempre 1).
 * @property speed        velocidad: 1 = normal.
 * @property repeatOne    true = repetir el video actual sin fin.
 * @property error        mensaje para el usuario si el video no se puede reproducir.
 */
data class VideoPlaybackState(
    val current: Video? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val pixelRatio: Float = 1f,
    val speed: Float = 1f,
    val repeatOne: Boolean = false,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val error: String? = null,
) {
    /** Ancho / alto de la imagen; 16:9 mientras no se conoce. */
    val aspectRatio: Float
        get() = if (videoWidth > 0 && videoHeight > 0) videoWidth * pixelRatio / videoHeight else 16f / 9f

    companion object {
        /** Velocidades que ofrece el botón de velocidad (se recorren en orden). */
        val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
    }
}
