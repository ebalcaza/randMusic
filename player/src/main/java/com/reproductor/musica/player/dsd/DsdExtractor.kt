package com.reproductor.musica.player.dsd

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.ParserException
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.SeekPoint
import androidx.media3.extractor.TrackOutput
import com.reproductor.musica.domain.audio.dsd.ByteArraySource
import com.reproductor.musica.domain.audio.dsd.DsdContainer
import com.reproductor.musica.domain.audio.dsd.DsdInfo
import com.reproductor.musica.domain.audio.dsd.DsdParser
import com.reproductor.musica.domain.audio.dsd.DsdToPcmConverter
import java.io.EOFException
import kotlin.math.roundToInt

/**
 * =====================================================================
 * DsdExtractor — enseña a ExoPlayer a reproducir .dsf y .dff
 * =====================================================================
 * ExoPlayer separa "abrir el archivo" (Extractor) de "decodificar".
 * Este Extractor lee el archivo DSD y le entrega a ExoPlayer audio PCM
 * de 24 bits YA convertido (MimeTypes.AUDIO_RAW), igual que hace con
 * un .wav. Así funcionan sin cambios: pausa, saltos, ecualizador,
 * amplificador, visualizador y notificación.
 *
 * La conversión DSD → PCM la hace [DsdToPcmConverter] (módulo :domain).
 *
 * Se registra en PlaybackService con [FACTORY] (va PRIMERO en la lista;
 * solo mira 16 bytes para reconocer el archivo, así que no frena al resto).
 *
 * Nota: la salida "DSD nativa" (DoP) a un DAC externo no está soportada:
 * Android no la permite en general. Se reproduce convertido a PCM.
 */
@UnstableApi
class DsdExtractor : Extractor {

    companion object {
        /** Bytes que se miran al principio para encontrar la cabecera. */
        private const val HEADER_PEEK = 64 * 1024

        /** Bytes por canal que se leen en cada vuelta en los .dff. */
        private const val DFF_CHUNK_PER_CHANNEL = 4096

        /** Unidad de salto en los .dff (bytes por canal). */
        private const val DFF_SEEK_UNIT = 1024

        /** Todos los formatos de ExoPlayer + DSD. */
        val FACTORY = ExtractorsFactory {
            arrayOf<Extractor>(DsdExtractor()) + DefaultExtractorsFactory().createExtractors()
        }
    }

    private lateinit var output: ExtractorOutput
    private var track: TrackOutput? = null
    private var info: DsdInfo? = null
    private var converter: DsdToPcmConverter? = null

    /** Muestras PCM (por canal) ya entregadas; da la hora de cada bloque. */
    private var framesWritten = 0L
    private var totalFrames = 0L
    /** true después de un salto: hay que limpiar el filtro y recalcular la hora. */
    private var pendingReset = false

    private var inBuf = ByteArray(0)
    private var pcmFloat = FloatArray(0)
    private var pcmBytes = ByteArray(0)

    override fun sniff(input: ExtractorInput): Boolean = try {
        val head = ByteArray(16)
        input.peekFully(head, 0, 16, true) && DsdParser.sniff(head) != null
    } catch (e: EOFException) {
        false
    }

    override fun init(output: ExtractorOutput) {
        this.output = output
    }

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        val info = this.info ?: return readHeader(input)
        val conv = converter!!

        if (pendingReset) {
            conv.reset()
            val bytesPerChannel = ((input.position - info.dataOffset).coerceAtLeast(0)) / info.channels
            framesWritten = bytesPerChannel / conv.decimationBytes
            pendingReset = false
        }

        val dataEnd = info.dataOffset + info.dataSize
        val remaining = dataEnd - input.position
        // Cada vuelta lee un "grupo" completo de todos los canales.
        val unit = if (info.container == DsdContainer.DSF) info.blockSizePerChannel * info.channels
        else conv.decimationBytes * info.channels
        val wanted = if (info.container == DsdContainer.DSF) unit
        else DFF_CHUNK_PER_CHANNEL * info.channels
        val len = (minOf(wanted.toLong(), remaining) / unit * unit).toInt()
        if (len <= 0 || framesWritten >= totalFrames) return Extractor.RESULT_END_OF_INPUT

        if (inBuf.size < len) inBuf = ByteArray(len)
        try {
            if (!input.readFully(inBuf, 0, len, true)) return Extractor.RESULT_END_OF_INPUT
        } catch (e: EOFException) {
            return Extractor.RESULT_END_OF_INPUT // archivo cortado: se termina acá
        }

        // --- DSD → PCM (float, intercalado) ---
        val ch = info.channels
        val perChannel = len / ch
        val maxFrames = perChannel / conv.decimationBytes + 1
        if (pcmFloat.size < maxFrames * ch) pcmFloat = FloatArray(maxFrames * ch)
        var frames = 0
        for (c in 0 until ch) {
            frames = if (info.container == DsdContainer.DSF) {
                conv.process(c, inBuf, c * info.blockSizePerChannel, 1, perChannel, pcmFloat, c, ch)
            } else {
                conv.process(c, inBuf, c, ch, perChannel, pcmFloat, c, ch)
            }
        }
        // El último bloque de un .dsf viene con relleno: no se pasa del final real.
        frames = minOf(frames.toLong(), totalFrames - framesWritten).toInt()
        if (frames <= 0) return Extractor.RESULT_CONTINUE

        // --- float → PCM 24 bits little-endian ---
        val size = frames * ch * 3
        if (pcmBytes.size < size) pcmBytes = ByteArray(size)
        var o = 0
        for (i in 0 until frames * ch) {
            val v = (pcmFloat[i].coerceIn(-1f, 1f) * 8_388_607f).roundToInt()
            pcmBytes[o] = v.toByte()
            pcmBytes[o + 1] = (v shr 8).toByte()
            pcmBytes[o + 2] = (v shr 16).toByte()
            o += 3
        }
        val t = track!!
        t.sampleData(ParsableByteArray(pcmBytes, size), size)
        val timeUs = framesWritten * C.MICROS_PER_SECOND / conv.outputSampleRate
        t.sampleMetadata(timeUs, C.BUFFER_FLAG_KEY_FRAME, size, 0, null)
        framesWritten += frames
        return Extractor.RESULT_CONTINUE
    }

    /** Primera vuelta: lee la cabecera y avisa a ExoPlayer qué audio va a salir. */
    private fun readHeader(input: ExtractorInput): Int {
        val buf = ByteArray(HEADER_PEEK)
        var total = 0
        while (total < HEADER_PEEK) {
            val n = input.peek(buf, total, HEADER_PEEK - total)
            if (n == C.RESULT_END_OF_INPUT) break
            total += n
        }
        input.resetPeekPosition()
        val parsed = DsdParser.parse(ByteArraySource(buf, total))
            ?: throw ParserException.createForMalformedContainer("Archivo DSD no válido o comprimido (DST)", null)

        val conv = DsdToPcmConverter(parsed.channels, parsed.sampleRate, parsed.lsbFirst)
        info = parsed
        converter = conv
        totalFrames = parsed.samplesPerChannel / 8 / conv.decimationBytes
        framesWritten = 0
        pendingReset = false

        val t = output.track(0, C.TRACK_TYPE_AUDIO)
        t.format(
            Format.Builder()
                .setSampleMimeType(MimeTypes.AUDIO_RAW)
                .setCodecs(parsed.label)
                .setChannelCount(parsed.channels)
                .setSampleRate(conv.outputSampleRate)
                .setPcmEncoding(C.ENCODING_PCM_24BIT)
                .setAverageBitrate(parsed.sampleRate * parsed.channels)
                .build()
        )
        track = t
        output.seekMap(DsdSeekMap(parsed, conv))
        output.endTracks()

        input.skipFully((parsed.dataOffset - input.position).toInt())
        return Extractor.RESULT_CONTINUE
    }

    override fun seek(position: Long, timeUs: Long) {
        pendingReset = true
    }

    override fun release() = Unit

    /**
     * Mapa de saltos: como el DSD tiene tamaño fijo por segundo, la posición
     * en bytes de cualquier momento se calcula con una cuenta.
     */
    private class DsdSeekMap(private val info: DsdInfo, conv: DsdToPcmConverter) : SeekMap {
        // Bytes por canal de cada "unidad" de salto (múltiplo del diezmado).
        private val unitPerChannel = if (info.container == DsdContainer.DSF) info.blockSizePerChannel
        else maxOf(DFF_SEEK_UNIT / conv.decimationBytes, 1) * conv.decimationBytes
        private val units = maxOf(info.dataSize / (unitPerChannel.toLong() * info.channels), 1)
        private val durationUs = info.samplesPerChannel * C.MICROS_PER_SECOND / info.sampleRate

        override fun isSeekable() = true
        override fun getDurationUs() = durationUs

        override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
            val bitsPerUnit = unitPerChannel * 8L
            val bit = timeUs.coerceAtLeast(0) * info.sampleRate / C.MICROS_PER_SECOND
            val index = (bit / bitsPerUnit).coerceIn(0, units - 1)
            val position = info.dataOffset + index * unitPerChannel * info.channels
            val time = index * bitsPerUnit * C.MICROS_PER_SECOND / info.sampleRate
            return SeekMap.SeekPoints(SeekPoint(time, position))
        }
    }
}
