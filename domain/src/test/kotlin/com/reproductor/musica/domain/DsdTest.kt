package com.reproductor.musica.domain

import com.reproductor.musica.domain.audio.dsd.ByteArraySource
import com.reproductor.musica.domain.audio.dsd.DsdContainer
import com.reproductor.musica.domain.audio.dsd.DsdParser
import com.reproductor.musica.domain.audio.dsd.DsdToPcmConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/** Tests del soporte DSD: cabeceras DSF/DFF, ID3 y conversión a PCM. */
class DsdTest {

    private val dsd64 = 2_822_400

    // ------------------------------------------------------------------
    // Conversión
    // ------------------------------------------------------------------

    /** Modulador sigma-delta de 2º orden: genera DSD real a partir de una señal. */
    private fun sigmaDelta(signal: (Int) -> Double, bits: Int): ByteArray {
        val out = ByteArray(bits / 8)
        var i1 = 0.0
        var i2 = 0.0
        var y = 0.0
        for (n in 0 until bits) {
            i1 += signal(n) - y
            i2 += i1 - y
            y = if (i2 >= 0) 1.0 else -1.0
            if (y > 0) out[n / 8] = (out[n / 8].toInt() or (0x80 ushr (n % 8))).toByte() // MSB primero
        }
        return out
    }

    @Test
    fun dsd64_sale_a_88200_hz() {
        val c = DsdToPcmConverter(2, dsd64, lsbFirst = false)
        assertEquals(88_200, c.outputSampleRate)
        assertEquals(4, c.decimationBytes)
        assertEquals(88_200, DsdToPcmConverter(2, dsd64 * 2, false).outputSampleRate)
        assertEquals(96_000, DsdToPcmConverter(2, 3_072_000, false).outputSampleRate)
    }

    @Test
    fun el_patron_de_silencio_da_casi_cero() {
        val c = DsdToPcmConverter(1, dsd64, lsbFirst = false)
        val input = ByteArray(8192) { DsdToPcmConverter.SILENCE }
        val out = FloatArray(4096)
        val n = c.process(0, input, 0, 1, input.size, out, 0, 1)
        assertEquals(2048, n)
        for (i in 0 until n) assertTrue("muestra $i = ${out[i]}", abs(out[i]) < 0.01f)
    }

    @Test
    fun un_seno_de_1khz_se_recupera() {
        val amp = 0.4
        val freq = 1000.0
        val bits = dsd64 / 10 // 0,1 s
        val dsd = sigmaDelta({ n -> amp * sin(2 * PI * freq * n / dsd64) }, bits)
        val gain = 1f
        val c = DsdToPcmConverter(1, dsd64, lsbFirst = false, gain = gain)
        val out = FloatArray(dsd.size)
        val n = c.process(0, dsd, 0, 1, dsd.size, out, 0, 1)

        // Se descarta el arranque del filtro; se compara con el seno ideal (retraso del filtro).
        val samples = out.copyOfRange(500, n)
        val rms = sqrt(samples.map { it * it.toDouble() }.average())
        assertEquals(amp / sqrt(2.0), rms, 0.02)

        // Frecuencia: cruces por cero ascendentes en ~0,094 s.
        var crossings = 0
        for (i in 1 until samples.size) if (samples[i - 1] < 0 && samples[i] >= 0) crossings++
        val seconds = samples.size / 88_200.0
        assertEquals(freq, crossings / seconds, 25.0)
    }

    @Test
    fun lsb_primero_da_el_mismo_resultado() {
        val dsd = sigmaDelta({ n -> 0.3 * sin(2 * PI * 440 * n / dsd64) }, dsd64 / 50)
        val reversed = ByteArray(dsd.size) { i -> (Integer.reverse(dsd[i].toInt() and 0xFF) ushr 24).toByte() }
        val a = FloatArray(dsd.size); val b = FloatArray(dsd.size)
        val n = DsdToPcmConverter(1, dsd64, false).process(0, dsd, 0, 1, dsd.size, a, 0, 1)
        DsdToPcmConverter(1, dsd64, true).process(0, reversed, 0, 1, reversed.size, b, 0, 1)
        // Se saltea el arranque (16 muestras = largo del filtro): ahí la historia
        // inicial de "silencio" queda distinta al invertir los bits.
        for (i in 20 until n) assertEquals(a[i], b[i], 1e-5f)
    }

    // ------------------------------------------------------------------
    // Cabeceras
    // ------------------------------------------------------------------

    private fun ByteArrayOutputStream.le32(v: Long) { for (i in 0 until 4) write(((v shr (8 * i)) and 0xFF).toInt()) }
    private fun ByteArrayOutputStream.le64(v: Long) { for (i in 0 until 8) write(((v shr (8 * i)) and 0xFF).toInt()) }
    private fun ByteArrayOutputStream.be16(v: Int) { write(v shr 8 and 0xFF); write(v and 0xFF) }
    private fun ByteArrayOutputStream.be32(v: Long) { for (i in 3 downTo 0) write(((v shr (8 * i)) and 0xFF).toInt()) }
    private fun ByteArrayOutputStream.be64(v: Long) { for (i in 7 downTo 0) write(((v shr (8 * i)) and 0xFF).toInt()) }
    private fun ByteArrayOutputStream.ascii(s: String) = write(s.toByteArray(Charsets.ISO_8859_1))

    /** Etiqueta ID3v2.3 con título, artista, álbum, año y pista. */
    private fun id3(): ByteArray {
        val frames = ByteArrayOutputStream()
        fun frame(id: String, text: String) {
            val body = byteArrayOf(3) + text.toByteArray(Charsets.UTF_8)
            frames.ascii(id); frames.be32(body.size.toLong()); frames.write(0); frames.write(0); frames.write(body)
        }
        frame("TIT2", "Canción Ñandú")
        frame("TPE1", "Artista")
        frame("TALB", "Disco SACD")
        frame("TYER", "2004")
        frame("TRCK", "3/12")
        val f = frames.toByteArray()
        val out = ByteArrayOutputStream()
        out.ascii("ID3"); out.write(3); out.write(0); out.write(0)
        val s = f.size
        out.write(s shr 21 and 0x7F); out.write(s shr 14 and 0x7F); out.write(s shr 7 and 0x7F); out.write(s and 0x7F)
        out.write(f)
        return out.toByteArray()
    }

    @Test
    fun lee_un_dsf_con_etiquetas() {
        val channels = 2
        val block = 4096
        val audio = ByteArray(block * channels * 2) { DsdToPcmConverter.SILENCE }
        val samples = (block * 2 * 8).toLong()
        val tag = id3()
        val dataStart = 28 + 52
        val metaPtr = (dataStart + 12 + audio.size).toLong()
        val out = ByteArrayOutputStream()
        out.ascii("DSD "); out.le64(28); out.le64(metaPtr + tag.size); out.le64(metaPtr)
        out.ascii("fmt "); out.le64(52); out.le32(1); out.le32(0); out.le32(2); out.le32(channels.toLong())
        out.le32(dsd64.toLong()); out.le32(1); out.le64(samples); out.le32(block.toLong()); out.le32(0)
        out.ascii("data"); out.le64((12 + audio.size).toLong()); out.write(audio)
        out.write(tag)
        val src = ByteArraySource(out.toByteArray())

        val info = DsdParser.parse(src)
        assertNotNull(info); info!!
        assertEquals(DsdContainer.DSF, info.container)
        assertEquals(2, info.channels)
        assertEquals(dsd64, info.sampleRate)
        assertEquals((dataStart + 12).toLong(), info.dataOffset)
        assertEquals(audio.size.toLong(), info.dataSize)
        assertTrue(info.lsbFirst)
        assertEquals("DSD64", info.label)
        assertEquals(samples * 1000 / dsd64, info.durationMs)

        val tags = DsdParser.readTags(src, info)!!
        assertEquals("Canción Ñandú", tags.title)
        assertEquals("Artista", tags.artist)
        assertEquals("Disco SACD", tags.album)
        assertEquals(2004, tags.year)
        assertEquals(3, tags.track)
    }

    @Test
    fun lee_un_dff_con_diin() {
        val channels = 2
        val audio = ByteArray(1000 * channels) { DsdToPcmConverter.SILENCE }
        val prop = ByteArrayOutputStream().apply {
            ascii("SND ")
            ascii("FS  "); be64(4); be32((dsd64 * 2).toLong())
            ascii("CHNL"); be64(2 + 4L * channels); be16(channels); ascii("SLFT"); ascii("SRGT")
            ascii("CMPR"); be64(14); ascii("DSD "); write(9); ascii("not comp"); write(0) // 4+1+9 = 14
        }.toByteArray()
        val title = "Título DFF".toByteArray(Charsets.UTF_8)
        val diti = ByteArrayOutputStream().apply { be32(title.size.toLong()); write(title) }.toByteArray()
        val body = ByteArrayOutputStream().apply {
            ascii("DSD ")
            ascii("FVER"); be64(4); be32(0x01050000)
            ascii("PROP"); be64(prop.size.toLong()); write(prop)
            ascii("DSD "); be64(audio.size.toLong()); write(audio)
            ascii("DIIN"); be64(12L + diti.size + (diti.size and 1)); ascii("DITI"); be64(diti.size.toLong()); write(diti)
            if (diti.size % 2 == 1) write(0)
        }.toByteArray()
        val file = ByteArrayOutputStream().apply { ascii("FRM8"); be64(body.size.toLong()); write(body) }.toByteArray()
        val src = ByteArraySource(file)

        val info = DsdParser.parse(src)!!
        assertEquals(DsdContainer.DFF, info.container)
        assertEquals(dsd64 * 2, info.sampleRate)
        assertEquals("DSD128", info.label)
        assertEquals(audio.size.toLong(), info.dataSize)
        assertEquals(1000L * 8, info.samplesPerChannel)
        assertEquals("Título DFF", DsdParser.readTags(src, info)?.title)
    }

    @Test
    fun rechaza_archivos_que_no_son_dsd() {
        assertNull(DsdParser.parse(ByteArraySource("RIFF....WAVEfmt xxxxxxxxxxxxxxxx".toByteArray())))
        assertTrue(DsdParser.isDsdFileName("Tema.DSF"))
        assertTrue(DsdParser.isDsdFileName("tema.dff"))
    }
}
