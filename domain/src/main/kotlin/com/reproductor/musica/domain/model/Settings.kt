package com.reproductor.musica.domain.model

/**
 * Qué muestra la vista de reproducción.
 * TIP: para agregar un visualizador nuevo, agregá un valor aquí y un
 * "renderer" en app/ui/components/visualizer/VisualizerRenderers.kt.
 */
enum class VisualizerMode(val label: String) {
    WAVE("Ondas"),
    BARS("Barras"),
    ALBUM_ART("Portada"),
}

/**
 * Preferencias del usuario (se guardan entre sesiones).
 *
 * @property themeKey       tema de colores. Las claves válidas están en
 *                          app/ui/theme/AppPalettes.kt ("dark" = predeterminado).
 * @property visualizerMode qué mostrar en la vista de reproducción.
 * @property eqEnabled      ecualizador encendido/apagado.
 * @property eqPresetKey    ajuste elegido (ver [EqualizerPresets]) o [EqualizerPresets.CUSTOM_KEY].
 * @property eqCustomLevels niveles del ajuste personalizado, en milibeles, uno por banda.
 * @property bassBoost      refuerzo de graves 0..1000.
 * @property loudnessGain   amplificador de volumen en milibeles (0 = apagado,
 *                          máximo [MAX_LOUDNESS_GAIN] = +10 dB).
 * @property customColors   los 5 colores del tema "Personalizado", en ARGB
 *                          (fondo, paneles, principal, acento, texto).
 *                          Vacía = todavía no se eligieron.
 * @property randomColorsOnStart modo aleatorio del tema personalizado: al abrir la
 *                          app se generan 5 colores nuevos al azar.
 * @property musicFolders   carpetas elegidas por el usuario (URIs "content://" del
 *                          selector de carpetas de Android) donde se buscan
 *                          archivos DSD (.dsf/.dff), que Android no indexa solo.
 */
data class Settings(
    val themeKey: String = DEFAULT_THEME,
    val customColors: List<Long> = emptyList(),
    val randomColorsOnStart: Boolean = false,
    val visualizerMode: VisualizerMode = VisualizerMode.WAVE,
    val eqEnabled: Boolean = true,
    val eqPresetKey: String = EqualizerPresets.FLAT.key,
    val eqCustomLevels: List<Int> = emptyList(),
    val bassBoost: Int = 0,
    val loudnessGain: Int = 0,
    val musicFolders: List<String> = emptyList(),
) {
    companion object {
        const val DEFAULT_THEME = "dark"
        /** Clave del tema armado con [customColors]. */
        const val CUSTOM_THEME = "custom"
        /** Tope del amplificador: +10 dB (1000 mB). Más, distorsiona mucho. */
        const val MAX_LOUDNESS_GAIN = 1000
    }
}
