package com.reproductor.musica.domain.audio

import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow

/**
 * =====================================================================
 * SpectrumAnalyzer — convierte datos crudos de audio en gráficos
 * =====================================================================
 * Matemática pura (sin Android), por eso vive en el dominio y se puede
 * probar con tests. La usa el módulo :player al recibir datos del
 * Visualizer de Android.
 *
 * TIP: para que las barras "salten" más o menos, cambiá [SENSITIVITY_DB].
 * Para más o menos barras, cambiá `barCount` al llamar a [toBars].
 */
object SpectrumAnalyzer {

    /** Rango de decibeles que se muestra (más chico = barras más altas). */
    private const val SENSITIVITY_DB = 50f

    /**
     * Forma de onda: Android entrega bytes sin signo 0..255 (128 = silencio).
     * Devuelve valores entre -1 y 1.
     */
    fun toWaveform(raw: ByteArray): FloatArray =
        FloatArray(raw.size) { i -> ((raw[i].toInt() and 0xFF) - 128) / 128f }

    /**
     * FFT de Android: [re0, reN/2, re1, im1, re2, im2, ...] con bytes con signo.
     * Agrupa las frecuencias en [barCount] barras con escala logarítmica
     * (más barras para graves y medios, como lo percibe el oído).
     * Devuelve valores entre 0 y 1.
     */
    fun toBars(fft: ByteArray, barCount: Int = 32): FloatArray {
        val bins = fft.size / 2
        if (bins < 2) return FloatArray(barCount)
        val magnitudes = FloatArray(bins)
        for (k in 1 until bins) {
            val re = fft[2 * k].toFloat()
            val im = fft[2 * k + 1].toFloat()
            magnitudes[k] = hypot(re, im)
        }
        val result = FloatArray(barCount)
        for (b in 0 until barCount) {
            // Rango de "bins" que cubre la barra b (crece exponencialmente).
            val start = (bins.toFloat().pow(b.toFloat() / barCount)).toInt().coerceAtLeast(1)
            val end = (bins.toFloat().pow((b + 1).toFloat() / barCount)).toInt()
                .coerceIn(start + 1, bins)
            var max = 0f
            for (k in start until end) if (magnitudes[k] > max) max = magnitudes[k]
            val db = 20 * log10(max.coerceAtLeast(1f))
            result[b] = (db / SENSITIVITY_DB).coerceIn(0f, 1f)
        }
        return result
    }
}
