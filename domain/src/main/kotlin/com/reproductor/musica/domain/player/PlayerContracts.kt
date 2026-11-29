package com.reproductor.musica.domain.player

import com.reproductor.musica.domain.model.EqualizerCapabilities
import com.reproductor.musica.domain.model.PlaybackState
import com.reproductor.musica.domain.model.RepeatMode
import com.reproductor.musica.domain.model.Song
import com.reproductor.musica.domain.model.Video
import com.reproductor.musica.domain.model.VideoPlaybackState
import com.reproductor.musica.domain.model.VisualizerFrame
import com.reproductor.musica.domain.model.VolumeState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * =====================================================================
 * Contratos de reproducción (los implementa el módulo :player)
 * =====================================================================
 * Son operaciones "tontas" (sin reglas de negocio). Las reglas, como
 * "al activar aleatorio el orden debe ser siempre distinto", viven en
 * los casos de uso (usecase/playback).
 */

/** Reproductor de música. */
interface MusicPlayer {
    /** Estado actual (patrón OBSERVER mediante StateFlow). */
    val state: StateFlow<PlaybackState>

    /** Reemplaza la cola por [songs] y empieza en [startIndex]. */
    fun setQueue(songs: List<Song>, startIndex: Int, playWhenReady: Boolean = true)

    fun play()
    fun pause()
    /** Detiene: pausa y vuelve al inicio de la canción. */
    fun stop()
    fun next()
    fun previous()
    fun seekTo(positionMs: Long)
    /** Avanza (positivo) o retrocede (negativo) [deltaMs] milisegundos. */
    fun seekBy(deltaMs: Long)

    fun setShuffleEnabled(enabled: Boolean)
    /** Genera un orden aleatorio NUEVO (la canción actual queda primera). */
    fun reshuffle()
    fun setRepeatMode(mode: RepeatMode)
}

/** Ecualizador, refuerzo de graves y visualizador. */
interface AudioEffectsController {
    /** Capacidades del ecualizador del teléfono; null si aún no hay audio o no está soportado. */
    val capabilities: StateFlow<EqualizerCapabilities?>

    fun setEqualizerEnabled(enabled: Boolean)
    /** Niveles en milibeles, uno por banda. */
    fun setBandLevels(levels: List<Int>)
    /** 0..1000 */
    fun setBassBoost(strength: Int)
    /** Amplificador: ganancia extra en milibeles (0 = apagado). */
    fun setLoudnessGain(gainMb: Int)

    /**
     * Cuadros del visualizador. La captura de audio se ENCIENDE solo mientras
     * alguien recolecta este Flow (ahorra batería) y se apaga al dejar de hacerlo.
     * Requiere el permiso RECORD_AUDIO; si no está, el Flow no emite nada.
     */
    fun visualizerFrames(): Flow<VisualizerFrame>
}

/**
 * Reproductor de VIDEO (fix3). Separado de [MusicPlayer]: la música vive
 * en un servicio en segundo plano; el video solo tiene sentido con la
 * pantalla a la vista, así que su motor se crea al reproducir y se libera
 * con [release] al salir de la pantalla.
 *
 * Dónde se DIBUJA la imagen es un detalle de Android: lo resuelve el
 * módulo :player (VideoSurfaceBinder), no este contrato.
 */
interface VideoPlayer {
    val state: StateFlow<VideoPlaybackState>

    /** Reemplaza la cola por [videos] y empieza a reproducir [startIndex]. */
    fun setQueue(videos: List<Video>, startIndex: Int)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    /** Avanza (positivo) o retrocede (negativo) [deltaMs] milisegundos. */
    fun seekBy(deltaMs: Long)
    fun next()
    fun previous()
    /** Velocidad de reproducción (1 = normal). */
    fun setSpeed(speed: Float)
    fun setRepeatOne(enabled: Boolean)
    /** Detiene y libera el decodificador (memoria y batería). */
    fun release()
}

/** Volumen del sistema (música). */
interface VolumeController {
    val volume: StateFlow<VolumeState>
    fun setVolume(value: Int)
    /** Vuelve a leer el volumen (por si se cambió con los botones físicos). */
    fun refresh()
}
