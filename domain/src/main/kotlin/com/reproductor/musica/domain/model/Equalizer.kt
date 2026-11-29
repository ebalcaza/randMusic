package com.reproductor.musica.domain.model

import kotlin.math.abs
import kotlin.math.ln

/**
 * =====================================================================
 * Ecualizador (capa DOMINIO)
 * =====================================================================
 * Cada teléfono tiene un ecualizador con distinta cantidad de bandas
 * (normalmente 5) y frecuencias. Por eso los ajustes predefinidos NO
 * guardan "banda 1, banda 2...", sino una CURVA: ganancia en dB para
 * frecuencias de referencia. Luego se adapta a las bandas reales del
 * teléfono (patrón STRATEGY: cada preset es una estrategia de curva).
 */

/**
 * Lo que el hardware del teléfono permite.
 * @property bandCenterHz   frecuencia central de cada banda, en Hz.
 * @property minLevel       nivel mínimo en milibeles (ej. -1500 = -15 dB).
 * @property maxLevel       nivel máximo en milibeles.
 * @property bassBoostSupported si el teléfono soporta refuerzo de graves.
 */
data class EqualizerCapabilities(
    val bandCenterHz: List<Int>,
    val minLevel: Int,
    val maxLevel: Int,
    val bassBoostSupported: Boolean,
    /** true si el teléfono permite el amplificador de volumen (LoudnessEnhancer). */
    val loudnessSupported: Boolean = false,
) {
    val bandCount: Int get() = bandCenterHz.size
}

/**
 * Un ajuste predefinido del ecualizador.
 * @property curve pares (frecuencia Hz → ganancia dB). Se interpola entre puntos.
 */
data class EqualizerPreset(
    val key: String,
    val name: String,
    val curve: List<Pair<Int, Float>>,
) {
    /**
     * Calcula el nivel (milibeles) de cada banda real del teléfono,
     * interpolando la curva en escala logarítmica (como oye el oído).
     */
    fun levelsFor(caps: EqualizerCapabilities): List<Int> =
        caps.bandCenterHz.map { hz ->
            val db = interpolate(hz)
            (db * 100).toInt().coerceIn(caps.minLevel, caps.maxLevel)
        }

    private fun interpolate(hz: Int): Float {
        if (curve.isEmpty()) return 0f
        val x = ln(hz.coerceAtLeast(1).toDouble())
        val first = curve.first()
        val last = curve.last()
        if (hz <= first.first) return first.second
        if (hz >= last.first) return last.second
        val upperIndex = curve.indexOfFirst { it.first >= hz }
        val (f0, g0) = curve[upperIndex - 1]
        val (f1, g1) = curve[upperIndex]
        val t = (x - ln(f0.toDouble())) / (ln(f1.toDouble()) - ln(f0.toDouble()))
        return (g0 + (g1 - g0) * t).toFloat()
    }
}

/**
 * Catálogo de ajustes predefinidos.
 * TIP: para agregar uno nuevo, creá otro `EqualizerPreset` y sumalo a [ALL].
 * Las frecuencias de referencia son 60, 230, 910, 3600 y 14000 Hz.
 */
object EqualizerPresets {
    const val CUSTOM_KEY = "custom"

    private fun curve(vararg db: Float) = listOf(60, 230, 910, 3600, 14000).zip(db.toList())

    val FLAT = EqualizerPreset("flat", "Plano", curve(0f, 0f, 0f, 0f, 0f))
    val ROCK = EqualizerPreset("rock", "Rock", curve(5f, 3f, -1f, 3f, 5f))
    val POP = EqualizerPreset("pop", "Pop", curve(-1f, 2f, 4f, 2f, -1f))
    val JAZZ = EqualizerPreset("jazz", "Jazz", curve(4f, 2f, -2f, 2f, 5f))
    val CLASSICAL = EqualizerPreset("classical", "Clásica", curve(5f, 3f, -2f, 4f, 4f))
    val ELECTRONIC = EqualizerPreset("electronic", "Electrónica", curve(6f, 4f, 0f, 2f, 5f))
    val HIP_HOP = EqualizerPreset("hiphop", "Hip-Hop", curve(6f, 4f, 0f, 1f, 3f))
    val VOCAL = EqualizerPreset("vocal", "Voces", curve(-2f, 0f, 4f, 3f, 0f))
    val BASS = EqualizerPreset("bass", "Más graves", curve(8f, 5f, 0f, 0f, 0f))
    val TREBLE = EqualizerPreset("treble", "Más agudos", curve(0f, 0f, 0f, 5f, 8f))

    val ALL: List<EqualizerPreset> =
        listOf(FLAT, ROCK, POP, JAZZ, CLASSICAL, ELECTRONIC, HIP_HOP, VOCAL, BASS, TREBLE)

    fun byKey(key: String): EqualizerPreset? = ALL.firstOrNull { it.key == key }

    /**
     * Regla única para saber qué niveles corresponden según las preferencias.
     * La usan tanto el que APLICA el ecualizador como la PANTALLA que lo muestra,
     * así nunca se contradicen.
     */
    fun resolveLevels(settings: Settings, caps: EqualizerCapabilities): List<Int> {
        if (settings.eqPresetKey == CUSTOM_KEY) {
            // Ajusta la lista guardada a la cantidad de bandas del teléfono.
            return List(caps.bandCount) { i ->
                (settings.eqCustomLevels.getOrNull(i) ?: 0).coerceIn(caps.minLevel, caps.maxLevel)
            }
        }
        return (byKey(settings.eqPresetKey) ?: FLAT).levelsFor(caps)
    }

    /** Texto legible de una frecuencia: 60 → "60 Hz", 14000 → "14 kHz". */
    fun formatHz(hz: Int): String =
        if (abs(hz) >= 1000) "${"%.1f".format(hz / 1000f).removeSuffix(".0").removeSuffix(",0")} kHz"
        else "$hz Hz"
}
