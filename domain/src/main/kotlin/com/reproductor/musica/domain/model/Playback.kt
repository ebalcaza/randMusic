package com.reproductor.musica.domain.model

/**
 * =====================================================================
 * Estado de la reproducción (capa DOMINIO)
 * =====================================================================
 */

/**
 * Modos de repetición. Patrón STATE: cada modo sabe cuál es el siguiente,
 * así el botón "repetir" solo llama a [next] sin un `when` gigante.
 *
 * TIP: para cambiar el orden del ciclo, modificá [next].
 */
enum class RepeatMode(val label: String) {
    OFF("Sin repetir"),
    ALL("Repetir lista"),
    ONE("Repetir canción"); // repite la misma canción indefinidamente

    fun next(): RepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

/** Datos de la canción que está sonando (lo que muestra la interfaz). */
data class NowPlaying(
    val songId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val artUri: String?,
)

/**
 * Foto instantánea del reproductor. La interfaz la observa y se redibuja.
 */
data class PlaybackState(
    val nowPlaying: NowPlaying? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
)

/**
 * Un "cuadro" del visualizador, ya normalizado e independiente de Android.
 * @property waveform  forma de onda, valores entre -1 y 1.
 * @property spectrum  barras de frecuencias (graves → agudos), entre 0 y 1.
 */
class VisualizerFrame(
    val waveform: FloatArray,
    val spectrum: FloatArray,
) {
    companion object {
        val EMPTY = VisualizerFrame(FloatArray(0), FloatArray(0))
    }
}

/** Volumen del sistema (pasos discretos de Android, ej. 0..15). */
data class VolumeState(val current: Int = 0, val max: Int = 15)
