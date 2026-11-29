package com.reproductor.musica.player.service

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.reproductor.musica.player.R

/**
 * =====================================================================
 * FallbackArtworkLoader — portada para la PANTALLA DE BLOQUEO
 * =====================================================================
 * Media3 usa un "BitmapLoader" para cargar la portada que muestran la
 * notificación y la pantalla de bloqueo. Este envoltorio (patrón
 * DECORATOR) usa el cargador normal y, si la canción NO tiene portada
 * (o no se puede leer), devuelve el CD de RandMusic
 * (res/drawable/player_default_artwork.xml) en vez de dejar el hueco vacío.
 *
 * TIP: para cambiar la imagen por defecto, reemplazá ese drawable.
 */
@OptIn(UnstableApi::class)
class FallbackArtworkLoader(
    private val context: Context,
    private val delegate: BitmapLoader,
) : BitmapLoader {

    /** Imagen por defecto (512×512 px), se dibuja una sola vez. */
    private val fallback: Bitmap by lazy {
        ContextCompat.getDrawable(context, R.drawable.player_default_artwork)!!.toBitmap(SIZE_PX, SIZE_PX)
    }

    override fun supportsMimeType(mimeType: String): Boolean = delegate.supportsMimeType(mimeType)

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = orFallback(delegate.decodeBitmap(data))

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = orFallback(delegate.loadBitmap(uri))

    /** Sin portada en los datos de la canción → imagen por defecto. */
    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap> =
        delegate.loadBitmapFromMetadata(metadata)?.let(::orFallback) ?: Futures.immediateFuture(fallback)

    /** Si la carga falla (no existe la portada), se usa la imagen por defecto. */
    private fun orFallback(future: ListenableFuture<Bitmap>): ListenableFuture<Bitmap> =
        Futures.catching(future, Throwable::class.java, { fallback }, MoreExecutors.directExecutor())

    private companion object {
        const val SIZE_PX = 512
    }
}
