package com.reproductor.musica.data.local

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.reproductor.musica.domain.model.Video

/**
 * =====================================================================
 * MediaStoreVideoDataSource — lee los videos del teléfono (fix3)
 * =====================================================================
 * Igual que [MediaStoreDataSource] pero sobre la tabla de VIDEOS de
 * MediaStore (memoria interna + tarjeta SD). Patrón ADAPTER: fila del
 * Cursor → [Video] del dominio.
 *
 * Permiso: READ_MEDIA_VIDEO (Android 13+) o READ_EXTERNAL_STORAGE
 * (Android 12 o menor). Sin permiso, el query lanza SecurityException.
 *
 * TIP: para ocultar videos muy cortos, agregá en `selection`
 *   "${MediaStore.Video.Media.DURATION} >= ?" con su argumento.
 */
class MediaStoreVideoDataSource(private val context: Context) {

    /** Devuelve todos los videos. Llamar desde Dispatchers.IO. */
    fun loadVideos(): List<Video> {
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.MIME_TYPE,
        )
        val videos = mutableListOf<Video>()
        context.contentResolver.query(collection, projection, null, null, null)?.use { c ->
            val id = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val title = c.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
            val name = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val bucket = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val duration = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val width = c.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val height = c.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val size = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val date = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val mime = c.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            while (c.moveToNext()) {
                val videoId = c.getLong(id)
                // Título: el de las etiquetas; si no hay, el nombre del archivo sin extensión.
                val fileName = c.getString(name).orEmpty()
                val shownTitle = c.getString(title)?.takeIf { it.isNotBlank() }
                    ?: fileName.substringBeforeLast('.').ifBlank { fileName }
                videos += Video(
                    id = videoId,
                    uri = ContentUris.withAppendedId(collection, videoId).toString(),
                    title = shownTitle.trim(),
                    folder = c.getString(bucket)?.takeIf { it.isNotBlank() } ?: Video.UNKNOWN_FOLDER,
                    durationMs = c.getLong(duration),
                    width = c.getInt(width),
                    height = c.getInt(height),
                    sizeBytes = c.getLong(size),
                    dateAddedSec = c.getLong(date),
                    mimeType = c.getString(mime).orEmpty(),
                )
            }
        }
        return videos
    }
}
