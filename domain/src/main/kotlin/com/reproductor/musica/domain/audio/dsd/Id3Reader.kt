package com.reproductor.musica.domain.audio.dsd

import java.nio.charset.Charset

/**
 * =====================================================================
 * Id3Reader — lector mínimo de etiquetas ID3v2 (v2.2, v2.3 y v2.4)
 * =====================================================================
 * Los .dsf guardan título/artista/álbum en una etiqueta ID3v2 (la misma
 * que usan los mp3). Android no la lee para DSD, así que la leemos acá.
 *
 * Solo se leen los cuadros que usa la app: título, artista, álbum,
 * género, año, pista y la POSICIÓN de la portada (no la imagen entera).
 */
object Id3Reader {

    /** Tope de seguridad: etiquetas de más de 64 MB se consideran dañadas. */
    private const val MAX_TAG_SIZE = 64 * 1024 * 1024

    /** Lee la etiqueta que empieza en [offset]. null si no hay una válida. */
    fun read(src: ByteSource, offset: Long): AudioTags? {
        val header = src.readExactly(offset, 10) ?: return null
        if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) return null
        val major = header.u8(3)
        val flags = header.u8(5)
        val size = synchsafe(header, 6)
        if (major !in 2..4 || size <= 0 || size > MAX_TAG_SIZE) return null

        // "Desincronización": rara vez se usa; se lee la etiqueta entera y se arregla.
        if (flags and 0x80 != 0) {
            val raw = src.readExactly(offset + 10, size) ?: return null
            val fixed = removeUnsync(raw)
            // La portada quedaría con posiciones corridas: se ignora en este caso.
            return parseFrames(ByteArraySource(fixed), 0, fixed.size.toLong(), major, flags)
                .copy(picturePosition = -1, pictureLength = 0)
        }
        return parseFrames(src, offset + 10, offset + 10 + size, major, flags)
    }

    private fun parseFrames(src: ByteSource, start: Long, end: Long, major: Int, flags: Int): AudioTags {
        var pos = start
        // Encabezado extendido (opcional): se saltea.
        if (major >= 3 && flags and 0x40 != 0) {
            val ext = src.readExactly(pos, 4) ?: return AudioTags()
            pos += if (major == 4) synchsafe(ext, 0).toLong() else 4 + ext.be32(0)
        }

        val idLen = if (major == 2) 3 else 4
        val headerLen = if (major == 2) 6 else 10
        var tags = AudioTags()
        var pictureType = -1
        while (pos + headerLen <= end) {
            val h = src.readExactly(pos, headerLen) ?: break
            if (h[0].toInt() == 0) break // relleno: no hay más cuadros
            val id = String(CharArray(idLen) { h.u8(it).toChar() })
            val size = when (major) {
                2 -> (h.u8(3) shl 16) or (h.u8(4) shl 8) or h.u8(5)
                3 -> h.be32(4).toInt()
                else -> synchsafe(h, 4)
            }
            val bodyPos = pos + headerLen
            if (size <= 0 || bodyPos + size > end) break

            when (id) {
                "TIT2", "TT2" -> tags = tags.copy(title = text(src, bodyPos, size))
                "TPE1", "TP1" -> tags = tags.copy(artist = text(src, bodyPos, size))
                "TALB", "TAL" -> tags = tags.copy(album = text(src, bodyPos, size))
                "TCON", "TCO" -> tags = tags.copy(genre = cleanGenre(text(src, bodyPos, size)))
                "TYER", "TYE", "TDRC" -> tags = tags.copy(year = leadingInt(text(src, bodyPos, size)))
                "TRCK", "TRK" -> tags = tags.copy(track = leadingInt(text(src, bodyPos, size)))
                "APIC", "PIC" -> {
                    // Se prefiere la "tapa" (tipo 3); si no, la primera imagen.
                    val pic = picture(src, bodyPos, size, major == 2)
                    if (pic != null && (pictureType != 3) && (pictureType == -1 || pic.third == 3)) {
                        tags = tags.copy(picturePosition = pic.first, pictureLength = pic.second)
                        pictureType = pic.third
                    }
                }
            }
            pos = bodyPos + size
        }
        return tags
    }

    /** Cuadro de texto: 1 byte de codificación + texto. Toma el primer valor. */
    private fun text(src: ByteSource, pos: Long, size: Int): String? {
        if (size > 64 * 1024) return null
        val b = src.readExactly(pos, size) ?: return null
        val s = String(b, 1, b.size - 1, charset(b.u8(0)))
        return s.split('\u0000').firstOrNull()?.trim()?.ifEmpty { null }
    }

    /** Portada: devuelve (posición de la imagen, largo, tipo de imagen). */
    private fun picture(src: ByteSource, pos: Long, size: Int, v22: Boolean): Triple<Long, Int, Int>? {
        val head = src.readExactly(pos, minOf(size, 1024)) ?: return null
        val enc = head.u8(0)
        var i = 1
        if (v22) i += 3 // formato de 3 letras ("JPG")
        else {
            while (i < head.size && head[i].toInt() != 0) i++ // tipo MIME terminado en 0
            i++
        }
        if (i >= head.size) return null
        val type = head.u8(i)
        i++
        // Descripción terminada en 0 (o en 00 00 si es UTF-16).
        val wide = enc == 1 || enc == 2
        while (i < head.size) {
            if (wide) {
                if (i + 1 < head.size && head[i].toInt() == 0 && head[i + 1].toInt() == 0) { i += 2; break }
                i += 2
            } else {
                if (head[i].toInt() == 0) { i++; break }
                i++
            }
        }
        val len = size - i
        if (len <= 0 || i > head.size) return null
        return Triple(pos + i, len, type)
    }

    private fun charset(enc: Int): Charset = when (enc) {
        1 -> Charsets.UTF_16
        2 -> Charsets.UTF_16BE
        3 -> Charsets.UTF_8
        else -> Charsets.ISO_8859_1
    }

    /** "(17)Rock" → "Rock"; "(17)" solo → null (código numérico viejo). */
    private fun cleanGenre(g: String?): String? {
        if (g == null) return null
        val s = g.replace(Regex("^\\(\\d+\\)"), "").trim()
        return if (s.isEmpty() || s.all { it.isDigit() }) null else s
    }

    /** "2004-05-01" → 2004, "3/12" → 3. */
    private fun leadingInt(s: String?): Int = s?.takeWhile { it.isDigit() }?.toIntOrNull() ?: 0

    /** Número "synchsafe": 4 bytes de 7 bits cada uno. */
    private fun synchsafe(b: ByteArray, i: Int): Int =
        (b.u8(i) and 0x7F shl 21) or (b.u8(i + 1) and 0x7F shl 14) or (b.u8(i + 2) and 0x7F shl 7) or (b.u8(i + 3) and 0x7F)

    /** Quita los 0x00 insertados después de cada 0xFF. */
    private fun removeUnsync(b: ByteArray): ByteArray {
        val out = java.io.ByteArrayOutputStream(b.size)
        var i = 0
        while (i < b.size) {
            out.write(b[i].toInt())
            if (b.u8(i) == 0xFF && i + 1 < b.size && b[i + 1].toInt() == 0) i++
            i++
        }
        return out.toByteArray()
    }
}
