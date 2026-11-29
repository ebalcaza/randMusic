package com.reproductor.musica.player

import android.content.Context
import com.reproductor.musica.domain.player.AudioEffectsController
import com.reproductor.musica.domain.player.MusicPlayer
import com.reproductor.musica.domain.player.VideoPlayer
import com.reproductor.musica.domain.player.VolumeController
import com.reproductor.musica.player.video.ExoVideoPlayer
import com.reproductor.musica.player.video.VideoSurfaceBinder
import com.reproductor.musica.player.controller.Media3MusicPlayer
import com.reproductor.musica.player.effects.AndroidAudioEffects
import com.reproductor.musica.player.volume.AndroidVolumeController

/**
 * =====================================================================
 * PlayerModule — punto de entrada del módulo de reproducción
 * =====================================================================
 * Patrones:
 *  - SINGLETON: una sola instancia por proceso. Hace falta porque tanto
 *    la interfaz (vía AppContainer) como PlaybackService (creado por
 *    Android, sin acceso al AppContainer) deben compartir el mismo
 *    ecualizador/visualizador.
 *  - FACTORY: crea las implementaciones y las expone como interfaces
 *    del dominio.
 *
 * Uso:  PlayerModule.get(context).musicPlayer
 */
class PlayerModule private constructor(context: Context) {

    private val appContext = context.applicationContext

    /** Implementación concreta; `internal` para que solo PlaybackService la conecte. */
    internal val effectsImpl = AndroidAudioEffects(appContext)

    val musicPlayer: MusicPlayer by lazy { Media3MusicPlayer(appContext) }
    val audioEffects: AudioEffectsController get() = effectsImpl
    val volumeController: VolumeController by lazy { AndroidVolumeController(appContext) }

    // ----- Video (fix3): una sola instancia que es contrato + superficie -----
    private val videoImpl by lazy { ExoVideoPlayer(appContext) }
    val videoPlayer: VideoPlayer get() = videoImpl
    /** Dónde se dibuja el video (lo usa solo la pantalla de video). */
    val videoSurface: VideoSurfaceBinder get() = videoImpl

    companion object {
        @Volatile private var instance: PlayerModule? = null

        fun get(context: Context): PlayerModule =
            instance ?: synchronized(this) {
                instance ?: PlayerModule(context).also { instance = it }
            }
    }
}
