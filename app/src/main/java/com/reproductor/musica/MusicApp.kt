package com.reproductor.musica

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import com.reproductor.musica.di.AppContainer

/**
 * =====================================================================
 * MusicApp
 * =====================================================================
 * Android crea esta clase UNA sola vez, antes que cualquier pantalla.
 * Construye el [AppContainer] (todas las dependencias de la app) y
 * arranca los procesos de fondo (sincronizar el ecualizador).
 *
 * También configura Coil (cargador de imágenes) para que sepa sacar
 * MINIATURAS de videos (fix3): con VideoFrameDecoder, un AsyncImage con
 * la uri de un video muestra un cuadro del video.
 *
 * Desde cualquier lugar con un Context:
 *     (context.applicationContext as MusicApp).container
 */
class MusicApp : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.start()
    }

    /** Cargador de imágenes de toda la app: portadas + miniaturas de video. */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components { add(VideoFrameDecoder.Factory()) }
            .crossfade(true)
            .build()
}
