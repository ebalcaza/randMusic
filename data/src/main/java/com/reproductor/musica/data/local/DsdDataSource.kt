package com.reproductor.musica.data.local

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.reproductor.musica.domain.audio.dsd.AudioTags
import com.reproductor.musica.domain.audio.dsd.ByteSource
import com.reproductor.musica.domain.audio.dsd.DsdInfo
import com.reproductor.musica.domain.audio.dsd.DsdParser
import com.reproductor.musica.domain.model.Song
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer

/**
 * =====================================================================
 * DsdDataSource — encuentra y lee archivos DSD (.dsf / .dff)
 * =====================================================================
 * Android (MediaStore) NO reconoce los archivos DSD: en la mayoría de los
 * teléfonos ni siquiera aparecen como "audio". Por eso:
 *  1. El usuario elige carpetas con el selector de Android (pantalla
 *     "Carpetas de música"); acá se recorren buscando .dsf/.dff.
 *  2. Si MediaStore sí los indexó (algunos teléfonos), los completa
 *     [enrich] leyendo la cabecera (duración) y las etiquetas.
 *
 * Los datos (título, duración...) se leen con el parser del dominio
 * ([DsdParser]). La portada incrustada se copia UNA vez por disco a la
 * caché de la app (carpeta "dsd_art") para que Coil la pueda mostrar.
 */
class DsdDataSource(private val context: Context) {

    /** Un archivo DSD ya leído. */
    class Parsed(val info: DsdInfo, val tags: AudioTags?, val artUri: String?)

    private val artDir: File by lazy { File(context.cacheDir, "dsd_art").apply { mkdirs() } }

    /**
     * Recorre las carpetas elegidas (y sus subcarpetas) y devuelve las
     * canciones DSD que encuentra. Carpetas sin permiso o borradas se ignoran.
     */
    fun loadFromFolders(treeUris: List<String>): List<Song> {
        val songs = mutableListOf<Song>()
        val seen = HashSet<String>()
        for (tree in treeUris) {
            runCatching {
                val treeUri = Uri.parse(tree)
                val rootId = DocumentsContract.getTreeDocumentId(treeUri)
                walk(treeUri, rootId, depth = 0) { docUri, name, parentId ->
                    if (seen.add(docUri.toString())) {
                        val parsed = read(docUri) ?: return@walk
                        songs += toSong(
                            id = stableId("file:$docUri"),
                            uri = docUri.toString(),
                            fileName = name,
                            parsed = parsed,
                            fallbackAlbumKey = "folder:$parentId",
                        )
                    }
                }
            }
        }
        return songs
    }

    /** Recorrido recursivo de una carpeta (máximo 12 niveles, por seguridad). */
    private fun walk(tree: Uri, docId: String, depth: Int, onFile: (Uri, String, String) -> Unit) {
        if (depth > 12) return
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
        val proj = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        val dirs = mutableListOf<String>()
        context.contentResolver.query(children, proj, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                val mime = c.getString(2)
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) dirs += id
                else if (DsdParser.isDsdFileName(name)) {
                    onFile(DocumentsContract.buildDocumentUriUsingTree(tree, id), name, docId)
                }
            }
        }
        for (d in dirs) walk(tree, d, depth + 1, onFile)
    }

    /**
     * Completa una canción DSD que vino de MediaStore (que no sabe leer DSD:
     * suele traer duración 0 y el nombre del archivo como título).
     * null si el archivo no se puede reproducir (ej. DSD comprimido DST).
     */
    fun enrich(song: Song, fileName: String): Song? {
        val parsed = read(Uri.parse(song.uri)) ?: return null
        val fromFile = toSong(song.id, song.uri, fileName, parsed, "album:${song.albumId}")
        return fromFile.copy(
            albumId = song.albumId,
            artist = parsed.tags?.artist ?: song.artist,
            album = parsed.tags?.album ?: song.album,
            genre = parsed.tags?.genre ?: song.genre,
            year = if (fromFile.year > 0) fromFile.year else song.year,
            artUri = parsed.artUri ?: song.artUri,
        )
    }

    /** Lee cabecera + etiquetas (+ portada si hace falta). null si no es DSD válido. */
    private fun read(uri: Uri): Parsed? = try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            FileInputStream(pfd.fileDescriptor).channel.use { channel ->
                val src = ByteSource { pos, dst, off, len -> channel.read(ByteBuffer.wrap(dst, off, len), pos) }
                val info = DsdParser.parse(src) ?: return null
                val tags = DsdParser.readTags(src, info)
                Parsed(info, tags, tags?.let { cacheArt(src, it) })
            }
        }
    } catch (e: Exception) {
        null // sin permiso, archivo dañado, proveedor que no permite leer con posición...
    }

    /** Copia la portada a la caché (una vez por disco) y devuelve su "file://". */
    private fun cacheArt(src: ByteSource, tags: AudioTags): String? {
        if (!tags.hasPicture || tags.pictureLength > 16 * 1024 * 1024) return null
        val key = java.lang.Long.toHexString(stableId("art:${tags.album}|${tags.artist}"))
        val file = File(artDir, "$key.img")
        if (!file.exists()) {
            val bytes = ByteArray(tags.pictureLength)
            var done = 0
            while (done < bytes.size) {
                val n = src.readAt(tags.picturePosition + done, bytes, done, bytes.size - done)
                if (n <= 0) return null
                done += n
            }
            file.writeBytes(bytes)
        }
        return Uri.fromFile(file).toString()
    }

    private fun toSong(id: Long, uri: String, fileName: String, parsed: Parsed, fallbackAlbumKey: String): Song {
        val tags = parsed.tags
        val album = tags?.album?.trim()?.ifEmpty { null }
        return Song(
            id = id,
            uri = uri,
            title = tags?.title ?: fileName.substringBeforeLast('.'),
            artist = tags?.artist ?: Song.UNKNOWN,
            album = album ?: Song.UNKNOWN,
            // Mismo disco = mismo nombre de álbum (o misma carpeta si no tiene).
            albumId = stableId(if (album != null) "album:${album.lowercase()}" else fallbackAlbumKey),
            genre = tags?.genre ?: Song.UNKNOWN,
            durationMs = parsed.info.durationMs,
            year = tags?.year ?: 0,
            track = tags?.track ?: 0,
            artUri = parsed.artUri ?: "",
            mimeType = parsed.info.container.mimeType,
        )
    }

    companion object {
        /**
         * Id estable a partir de un texto (hash FNV-1a de 64 bits), siempre
         * NEGATIVO para no chocar con los ids de MediaStore (positivos).
         * Estable = las listas propias siguen encontrando la canción.
         */
        fun stableId(text: String): Long {
            var h = -0x340d631b7bdddcdbL // 0xcbf29ce484222325
            for (ch in text) {
                h = h xor ch.code.toLong()
                h *= 0x100000001b3L
            }
            return h or Long.MIN_VALUE
        }
    }
}
