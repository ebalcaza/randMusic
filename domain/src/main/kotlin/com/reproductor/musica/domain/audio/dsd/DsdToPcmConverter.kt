package com.reproductor.musica.domain.audio.dsd

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * =====================================================================
 * DsdToPcmConverter — convierte DSD (1 bit) a PCM (muestras normales)
 * =====================================================================
 * Cómo funciona (versión corta):
 *  1. Cada bit DSD vale +1 (bit 1) o -1 (bit 0). El sonido está en el
 *     PROMEDIO de muchos bits seguidos; el resto es ruido muy agudo
 *     (ultrasónico, por encima de 50 kHz).
 *  2. Un filtro "pasa bajos" (FIR, ventana Blackman) quita ese ruido.
 *  3. Como ya no hay agudos extremos, alcanza con quedarse con una muestra
 *     cada N bits ("diezmado"): DSD64 (2,8 MHz) → PCM 88.2 kHz.
 *
 * Truco de velocidad (como dsd2pcm): en vez de multiplicar bit por bit,
 * se precalcula una TABLA con el aporte de cada byte posible (256 valores)
 * en cada posición del filtro. Cada muestra de salida es solo una suma
 * de [filterBytes] valores de la tabla.
 *
 * Frecuencias de salida: DSD64/128/256/512 → 88.2 kHz (o 96 kHz si el
 * archivo es de la familia de 48 kHz). Android remuestrea si hace falta.
 *
 * @param channels   canales del archivo.
 * @param dsdRate    bits por segundo y canal (2822400 = DSD64).
 * @param lsbFirst   true si el primer bit en el tiempo es el bit 0 (DSF).
 * @param gain       volumen. El "0 dB" del SACD es 50 % de modulación
 *                   (= -6 dB en PCM); 1.5 lo acerca al volumen de un CD.
 */
class DsdToPcmConverter(
    val channels: Int,
    dsdRate: Int,
    private val lsbFirst: Boolean,
    gain: Float = DEFAULT_GAIN,
) {
    companion object {
        const val DEFAULT_GAIN = 1.5f

        /** Patrón de "silencio" DSD (4 unos y 4 ceros → promedio 0). */
        const val SILENCE: Byte = 0x69

        /** Invierte el orden de los bits de un byte (LSB primero → MSB primero). */
        private val REVERSE = IntArray(256) { b ->
            var r = 0
            for (i in 0 until 8) if (b and (1 shl i) != 0) r = r or (0x80 ushr i)
            r
        }
    }

    /** Bytes de entrada (por canal) por cada muestra de salida. */
    val decimationBytes: Int

    /** Frecuencia del PCM de salida (Hz). */
    val outputSampleRate: Int

    /** Largo del filtro en bytes (×8 = coeficientes). */
    private val filterBytes: Int

    /** tabla[k * 256 + byte] = aporte de ese byte en la posición k del filtro. */
    private val table: FloatArray

    // Historia de cada canal: buffer duplicado para leer la ventana sin módulo.
    private val history: Array<ByteArray>
    private val writePos = IntArray(channels)
    private val phase = IntArray(channels)

    init {
        require(channels > 0 && dsdRate > 0)
        val bytesPerSecond = dsdRate / 8
        var d = 1
        while (bytesPerSecond / (d * 2) >= 80_000) d *= 2
        decimationBytes = d
        outputSampleRate = bytesPerSecond / d
        filterBytes = 16 * d

        // --- Diseño del filtro: sinc con ventana Blackman ---
        val taps = filterBytes * 8
        val cutoff = 0.45 * outputSampleRate / dsdRate // relativo a la frecuencia DSD
        val m = taps - 1
        val h = DoubleArray(taps) { n ->
            val x = n - m / 2.0
            val sinc = if (x == 0.0) 2 * cutoff else sin(2 * PI * cutoff * x) / (PI * x)
            val w = 0.42 - 0.5 * cos(2 * PI * n / m) + 0.08 * cos(4 * PI * n / m)
            sinc * w
        }
        val norm = gain / h.sum()

        // --- Tabla por byte: el bit 0 es el más reciente (orden MSB primero) ---
        table = FloatArray(filterBytes * 256)
        for (k in 0 until filterBytes) {
            for (b in 0 until 256) {
                var acc = 0.0
                for (j in 0 until 8) {
                    val bit = if ((b shr j) and 1 == 1) 1.0 else -1.0
                    acc += h[k * 8 + j] * bit
                }
                table[k * 256 + b] = (acc * norm).toFloat()
            }
        }
        history = Array(channels) { ByteArray(filterBytes * 2) }
        reset()
    }

    /** Borra la historia (llamar después de saltar a otra parte de la canción). */
    fun reset() {
        val silence = (if (lsbFirst) REVERSE[SILENCE.toInt() and 0xFF] else SILENCE.toInt() and 0xFF).toByte()
        for (h in history) h.fill(silence)
        writePos.fill(0)
        phase.fill(0)
    }

    /**
     * Procesa [count] bytes DSD de UN canal.
     *
     * @param src       datos de entrada.
     * @param srcOffset dónde está el primer byte de este canal.
     * @param srcStride distancia entre bytes del canal (DSF: 1; DFF: cantidad de canales).
     * @param out       salida PCM (-1..1 aprox.), intercalada.
     * @param outOffset posición de la primera muestra de este canal.
     * @param outStride distancia entre muestras del canal (= canales).
     * @return cuántas muestras se escribieron.
     */
    fun process(
        channel: Int,
        src: ByteArray, srcOffset: Int, srcStride: Int, count: Int,
        out: FloatArray, outOffset: Int, outStride: Int,
    ): Int {
        val hist = history[channel]
        val len = filterBytes
        val d = decimationBytes
        var w = writePos[channel]
        var ph = phase[channel]
        var o = outOffset
        var written = 0
        var s = srcOffset
        for (i in 0 until count) {
            var b = src[s].toInt() and 0xFF
            s += srcStride
            if (lsbFirst) b = REVERSE[b]
            w++
            if (w == len) w = 0
            hist[w] = b.toByte()
            hist[w + len] = b.toByte()
            ph++
            if (ph == d) {
                ph = 0
                // El byte más nuevo está en w+len; el de "edad" k en w+len-k.
                var acc = 0f
                var idx = w + len
                var t = 0
                for (k in 0 until len) {
                    acc += table[t + (hist[idx].toInt() and 0xFF)]
                    idx--
                    t += 256
                }
                out[o] = acc
                o += outStride
                written++
            }
        }
        writePos[channel] = w
        phase[channel] = ph
        return written
    }
}
