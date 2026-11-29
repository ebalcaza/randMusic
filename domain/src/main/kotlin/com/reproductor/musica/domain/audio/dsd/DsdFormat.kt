package com.reproductor.musica.domain.audio.dsd

import kotlin.math.roundToInt

/**
 * =====================================================================
 * DSD — modelos y lectura de cabeceras (Kotlin puro, sin Android)
 * =====================================================================
 * DSD ("Direct Stream Digital") es el formato del SACD: en vez de
 * muestras de 16/24 bits a 44.1 kHz, guarda 1 BIT por muestra a una
 * velocidad altísima (DSD64 = 2.822.400 bits por segundo y canal).
 *
 * Hay dos "envases" de archivo:
 *  - .dsf  (Sony):    little-endian, datos en bloques de 4096 bytes por
 *                     canal, etiquetas ID3v2 al final del archivo.
 *  - .dff  (Philips, "DSDIFF"): big-endian estilo IFF, bytes intercalados
 *                     canal por canal, etiquetas en el bloque DIIN o ID3.
 *
 * Android no sabe leer DSD: este paquete lee la cabecera ([DsdParser]),
 * las etiquetas ([Id3Reader]) y convierte el audio a PCM normal
 * ([DsdToPcmConverter]) para que ExoPlayer lo pueda reproducir.
 *
 * Se usa desde :data (leer título/duración) y :player (reproducir).
 */

/** Tipo de archivo DSD. */
enum class DsdContainer(val extension: String, val mimeType: String) {
    DSF("dsf", "audio/x-dsf"),
    DFF("dff", "audio/x-dff"),
}

/**
 * Lo que dice la cabecera de un archivo DSD.
 *
 * @property sampleRate          bits por segundo y canal (2822400 = DSD64).
 * @property samplesPerChannel   cantidad total de bits por canal (define la duración).
 * @property dataOffset          posición (byte) donde empieza el audio.
 * @property dataSize            bytes de audio (todos los canales).
 * @property blockSizePerChannel DSF: bytes seguidos de cada canal (4096).
 *                               DFF: 1 (un byte de cada canal, intercalados).
 * @property lsbFirst            true si el primer bit en el tiempo es el bit 0 del byte (DSF).
 * @property metadataOffset      DSF: posición de la etiqueta ID3 (0 = no tiene).
 */
data class DsdInfo(
    val container: DsdContainer,
    val channels: Int,
    val sampleRate: Int,
    val samplesPerChannel: Long,
    val dataOffset: Long,
    val dataSize: Long,
    val blockSizePerChannel: Int,
    val lsbFirst: Boolean,
    val metadataOffset: Long = 0,
) {
    /** Duración en milisegundos. */
    val durationMs: Long get() = if (sampleRate <= 0) 0 else samplesPerChannel * 1000 / sampleRate

    /** "DSD64", "DSD128", "DSD256"... (múltiplo de 44.1 kHz, redondeado). */
    val label: String
        get() {
            val multiple = (sampleRate / 44_100.0 / 64).roundToInt().coerceAtLeast(1) * 64
            return "DSD$multiple"
        }
}

/**
 * Etiquetas de un archivo (título, artista...). null = el archivo no lo trae.
 * La portada NO se copia a memoria: se guarda dónde está ([picturePosition]
 * y [pictureLength]) para leerla solo si hace falta.
 */
data class AudioTags(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val genre: String? = null,
    val year: Int = 0,
    val track: Int = 0,
    val picturePosition: Long = -1,
    val pictureLength: Int = 0,
) {
    val hasPicture: Boolean get() = picturePosition >= 0 && pictureLength > 0

    /** Completa los datos que faltan con los de [other]. */
    fun orElse(other: AudioTags?): AudioTags = if (other == null) this else AudioTags(
        title = title ?: other.title,
        artist = artist ?: other.artist,
        album = album ?: other.album,
        genre = genre ?: other.genre,
        year = if (year > 0) year else other.year,
        track = if (track > 0) track else other.track,
        picturePosition = if (hasPicture) picturePosition else other.picturePosition,
        pictureLength = if (hasPicture) pictureLength else other.pictureLength,
    )
}

/**
 * Lectura "con posición" de un archivo (acceso aleatorio).
 * Devuelve los bytes leídos, o un número <= 0 si se terminó el archivo.
 * En Android se implementa con un FileChannel; en tests, con un ByteArray.
 */
fun interface ByteSource {
    fun readAt(position: Long, dst: ByteArray, offset: Int, length: Int): Int
}

/** ByteSource sobre un arreglo en memoria (los primeros [length] bytes). */
class ByteArraySource(private val data: ByteArray, private val length: Int = data.size) : ByteSource {
    override fun readAt(position: Long, dst: ByteArray, offset: Int, length: Int): Int {
        if (position < 0 || position >= this.length) return -1
        val n = minOf(length.toLong(), this.length - position).toInt()
        System.arraycopy(data, position.toInt(), dst, offset, n)
        return n
    }
}

/** Lee exactamente [length] bytes en [position]; null si el archivo es más corto. */
internal fun ByteSource.readExactly(position: Long, length: Int): ByteArray? {
    val out = ByteArray(length)
    var done = 0
    while (done < length) {
        val n = readAt(position + done, out, done, length - done)
        if (n <= 0) return null
        done += n
    }
    return out
}

// ---------------------------------------------------------------------
// Ayudas para leer números de un ByteArray.
// ---------------------------------------------------------------------
internal fun ByteArray.u8(i: Int): Int = this[i].toInt() and 0xFF
internal fun ByteArray.le32(i: Int): Long =
    (u8(i).toLong()) or (u8(i + 1).toLong() shl 8) or (u8(i + 2).toLong() shl 16) or (u8(i + 3).toLong() shl 24)
internal fun ByteArray.le64(i: Int): Long = le32(i) or (le32(i + 4) shl 32)
internal fun ByteArray.be16(i: Int): Int = (u8(i) shl 8) or u8(i + 1)
internal fun ByteArray.be32(i: Int): Long =
    (u8(i).toLong() shl 24) or (u8(i + 1).toLong() shl 16) or (u8(i + 2).toLong() shl 8) or u8(i + 3).toLong()
internal fun ByteArray.be64(i: Int): Long = (be32(i) shl 32) or be32(i + 4)
internal fun ByteArray.fourCc(i: Int): String = String(CharArray(4) { (this[i + it].toInt() and 0xFF).toChar() })

/**
 * Lector de cabeceras DSF / DFF.
 */
object DsdParser {

    /** Archivos que hay que tratar como DSD (por la extensión). */
    fun isDsdFileName(name: String): Boolean =
        name.endsWith(".dsf", ignoreCase = true) || name.endsWith(".dff", ignoreCase = true)

    /** Mira los primeros 16 bytes: ¿es un DSF o un DFF? */
    fun sniff(head: ByteArray, length: Int = head.size): DsdContainer? {
        if (length < 16) return null
        return when {
            head.fourCc(0) == "DSD " && head.le64(4) == 28L -> DsdContainer.DSF
            head.fourCc(0) == "FRM8" && head.fourCc(12) == "DSD " -> DsdContainer.DFF
            else -> null
        }
    }

    /** Lee la cabecera. null si el archivo no es DSD o usa algo no soportado (ej. DST comprimido). */
    fun parse(src: ByteSource): DsdInfo? {
        val head = src.readExactly(0, 16) ?: return null
        return when (sniff(head)) {
            DsdContainer.DSF -> parseDsf(src)
            DsdContainer.DFF -> parseDff(src)
            null -> null
        }
    }

    /** Lee las etiquetas (título, artista, álbum...). null si no tiene. */
    fun readTags(src: ByteSource, info: DsdInfo): AudioTags? = runCatching {
        when (info.container) {
            DsdContainer.DSF ->
                if (info.metadataOffset > 0) Id3Reader.read(src, info.metadataOffset) else null
            DsdContainer.DFF -> readDffTags(src)
        }
    }.getOrNull()

    // ------------------------------- DSF -------------------------------
    // [DSD ][tamaño=28][tamaño total][puntero ID3]  (28 bytes)
    // [fmt ][tamaño=52][versión][formato][tipo canal][canales][frecuencia]
    //       [bits por muestra][muestras por canal][tamaño de bloque][reservado]
    // [data][tamaño][audio...]
    private fun parseDsf(src: ByteSource): DsdInfo? {
        val dsd = src.readExactly(0, 28) ?: return null
        val metadataOffset = dsd.le64(20)
        val fmt = src.readExactly(28, 52) ?: return null
        if (fmt.fourCc(0) != "fmt ") return null
        val fmtSize = fmt.le64(4)
        val formatId = fmt.le32(16)
        val channels = fmt.le32(24).toInt()
        val sampleRate = fmt.le32(28).toInt()
        val bitsPerSample = fmt.le32(32).toInt()
        val sampleCount = fmt.le64(36)
        val blockSize = fmt.le32(44).toInt()
        if (formatId != 0L || channels !in 1..8 || sampleRate <= 0 || blockSize <= 0) return null

        val dataPos = 28 + fmtSize
        val data = src.readExactly(dataPos, 12) ?: return null
        if (data.fourCc(0) != "data") return null
        return DsdInfo(
            container = DsdContainer.DSF,
            channels = channels,
            sampleRate = sampleRate,
            samplesPerChannel = sampleCount,
            dataOffset = dataPos + 12,
            dataSize = data.le64(4) - 12,
            blockSizePerChannel = blockSize,
            lsbFirst = bitsPerSample == 1,
            metadataOffset = metadataOffset,
        )
    }

    // ------------------------------- DFF -------------------------------
    // [FRM8][tamaño][DSD ] y adentro bloques: [id][tamaño 8 bytes][datos]
    //   FVER = versión, PROP/SND = propiedades (FS, CHNL, CMPR),
    //   DSD  = el audio, DST = audio comprimido (no soportado),
    //   DIIN = título/artista, ID3 = etiqueta ID3 (no estándar, pero común).
    private fun parseDff(src: ByteSource): DsdInfo? {
        val frm = src.readExactly(0, 16) ?: return null
        val end = 12 + frm.be64(4)
        var pos = 16L
        var sampleRate = 0
        var channels = 0
        var compression = "DSD "
        while (pos + 12 <= end) {
            val h = src.readExactly(pos, 12) ?: return null
            val id = h.fourCc(0)
            val size = h.be64(4)
            when (id) {
                "PROP" -> {
                    var p = pos + 16 // salta "PROP"+tamaño y "SND "
                    val propEnd = pos + 12 + size
                    while (p + 12 <= propEnd) {
                        val sh = src.readExactly(p, 12) ?: return null
                        val sid = sh.fourCc(0)
                        val ssize = sh.be64(4)
                        when (sid) {
                            "FS  " -> sampleRate = (src.readExactly(p + 12, 4) ?: return null).be32(0).toInt()
                            "CHNL" -> channels = (src.readExactly(p + 12, 2) ?: return null).be16(0)
                            "CMPR" -> compression = (src.readExactly(p + 12, 4) ?: return null).fourCc(0)
                        }
                        p += 12 + ssize + (ssize and 1)
                    }
                }
                "DST " -> return null // DSD comprimido: no soportado
                "DSD " -> {
                    if (compression != "DSD " || channels !in 1..8 || sampleRate <= 0) return null
                    return DsdInfo(
                        container = DsdContainer.DFF,
                        channels = channels,
                        sampleRate = sampleRate,
                        samplesPerChannel = size / channels * 8,
                        dataOffset = pos + 12,
                        dataSize = size,
                        blockSizePerChannel = 1,
                        lsbFirst = false,
                    )
                }
            }
            pos += 12 + size + (size and 1)
        }
        return null
    }

    private fun readDffTags(src: ByteSource): AudioTags? {
        val frm = src.readExactly(0, 16) ?: return null
        val end = 12 + frm.be64(4)
        var pos = 16L
        var diin: AudioTags? = null
        var id3: AudioTags? = null
        while (pos + 12 <= end) {
            val h = src.readExactly(pos, 12) ?: break
            val size = h.be64(4)
            when (h.fourCc(0)) {
                "ID3 " -> id3 = Id3Reader.read(src, pos + 12)
                "DIIN" -> diin = readDiin(src, pos + 12, pos + 12 + size)
            }
            pos += 12 + size + (size and 1)
        }
        return id3?.orElse(diin) ?: diin
    }

    /** DIIN: DITI = título, DIAR = artista (4 bytes de largo + texto). */
    private fun readDiin(src: ByteSource, start: Long, end: Long): AudioTags {
        var title: String? = null
        var artist: String? = null
        var p = start
        while (p + 12 <= end) {
            val h = src.readExactly(p, 12) ?: break
            val size = h.be64(4)
            val id = h.fourCc(0)
            if ((id == "DITI" || id == "DIAR") && size in 4..4096) {
                val body = src.readExactly(p + 12, size.toInt())
                if (body != null) {
                    val count = body.be32(0).toInt().coerceIn(0, body.size - 4)
                    val text = String(body, 4, count, Charsets.UTF_8).trim().ifEmpty { null }
                    if (id == "DITI") title = text else artist = text
                }
            }
            p += 12 + size + (size and 1)
        }
        return AudioTags(title = title, artist = artist)
    }
}
