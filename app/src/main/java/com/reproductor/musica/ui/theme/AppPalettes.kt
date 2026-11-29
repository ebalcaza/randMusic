package com.reproductor.musica.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.reproductor.musica.domain.model.Settings
import kotlin.random.Random

/**
 * =====================================================================
 * Paletas de colores de la interfaz
 * =====================================================================
 * Cada tema tiene MÁS de 4 colores y usa:
 *  - degradés (gradientes) en el fondo y en los visualizadores,
 *  - un color principal + su COMPLEMENTARIO (opuesto en el círculo
 *    cromático) para resaltar elementos secundarios,
 *  - dos tonos para las filas alternadas de las listas.
 *
 * Patrón REGISTRY: [AppPalettes.ALL] es el catálogo; la app busca el tema
 * por su clave (`key`), que es lo que se guarda en las preferencias.
 *
 * TIP: para agregar un tema nuevo, copiá uno existente, cambiá `key`,
 * `name` y los colores, y agregalo a la lista ALL. Nada más.
 */
data class AppPalette(
    val key: String,
    val name: String,
    val isDark: Boolean,
    /** Fondo general. */
    val background: Color,
    /** Tarjetas, barras superiores, diálogos. */
    val surface: Color,
    /** Filas pares e impares de las listas (alternan). */
    val rowEven: Color,
    val rowOdd: Color,
    /** Color principal (botón play, controles activos, barras de progreso). */
    val primary: Color,
    /** Texto/íconos sobre el color principal. */
    val onPrimary: Color,
    /** Color complementario del principal (detalles, chips, acentos). */
    val complementary: Color,
    /** Texto principal y secundario. */
    val text: Color,
    val textSecondary: Color,
    /** Degradé del fondo (de arriba hacia abajo). */
    val backgroundGradient: List<Color>,
    /** Degradé de ondas y barras del visualizador. */
    val visualizerGradient: List<Color>,
)

object AppPalettes {

    /** Modo OSCURO — predeterminado: negro, verde, gris y blanco. */
    val DARK = AppPalette(
        key = "dark", name = "Oscuro", isDark = true,
        background = Color(0xFF0B0F0D),
        surface = Color(0xFF161B18),
        rowEven = Color(0xFF111613),
        rowOdd = Color(0xFF1B221E),
        primary = Color(0xFF1DB954),          // verde
        onPrimary = Color(0xFF04140A),
        complementary = Color(0xFFB9C2BD),    // gris claro
        text = Color(0xFFFFFFFF),             // blanco
        textSecondary = Color(0xFF8E9993),    // gris
        backgroundGradient = listOf(Color(0xFF0B0F0D), Color(0xFF10291B), Color(0xFF0B0F0D)),
        visualizerGradient = listOf(Color(0xFF0E8A3D), Color(0xFF1DB954), Color(0xFF8CF5B4), Color(0xFFFFFFFF)),
    )

    /** Modo CLARO: blanco, violeta y su complementario ámbar. */
    val LIGHT = AppPalette(
        key = "light", name = "Claro", isDark = false,
        background = Color(0xFFF6F7FB),
        surface = Color(0xFFFFFFFF),
        rowEven = Color(0xFFFFFFFF),
        rowOdd = Color(0xFFECEFF6),
        primary = Color(0xFF5B3CC4),
        onPrimary = Color(0xFFFFFFFF),
        complementary = Color(0xFFE8A317),
        text = Color(0xFF1A1C24),
        textSecondary = Color(0xFF5E6373),
        backgroundGradient = listOf(Color(0xFFFFFFFF), Color(0xFFE9E4FA), Color(0xFFFFF3DC)),
        visualizerGradient = listOf(Color(0xFF5B3CC4), Color(0xFF8E6CF0), Color(0xFFE8A317)),
    )

    /** Modo ROJO: rojos profundos + cian complementario. */
    val RED = AppPalette(
        key = "red", name = "Rojo", isDark = true,
        background = Color(0xFF150407),
        surface = Color(0xFF26090E),
        rowEven = Color(0xFF1C060A),
        rowOdd = Color(0xFF2B0B11),
        primary = Color(0xFFE53935),
        onPrimary = Color(0xFFFFFFFF),
        complementary = Color(0xFF26C6DA),
        text = Color(0xFFFFF1F2),
        textSecondary = Color(0xFFD39CA3),
        backgroundGradient = listOf(Color(0xFF150407), Color(0xFF4A0E17), Color(0xFF150407)),
        visualizerGradient = listOf(Color(0xFF8E0E1C), Color(0xFFE53935), Color(0xFFFF8A80), Color(0xFF26C6DA)),
    )

    /** Modo AZUL: azules + naranja complementario. */
    val BLUE = AppPalette(
        key = "blue", name = "Azul", isDark = true,
        background = Color(0xFF050B1A),
        surface = Color(0xFF0D1830),
        rowEven = Color(0xFF081123),
        rowOdd = Color(0xFF0F1D3A),
        primary = Color(0xFF2979FF),
        onPrimary = Color(0xFFFFFFFF),
        complementary = Color(0xFFFF9100),
        text = Color(0xFFEAF1FF),
        textSecondary = Color(0xFF8FA6CF),
        backgroundGradient = listOf(Color(0xFF050B1A), Color(0xFF0C2459), Color(0xFF050B1A)),
        visualizerGradient = listOf(Color(0xFF0D47A1), Color(0xFF2979FF), Color(0xFF82B1FF), Color(0xFFFF9100)),
    )

    /** Modo VERDE: verdes esmeralda + magenta complementario. */
    val GREEN = AppPalette(
        key = "green", name = "Verde", isDark = true,
        background = Color(0xFF03140B),
        surface = Color(0xFF082616),
        rowEven = Color(0xFF051B0F),
        rowOdd = Color(0xFF0A2C19),
        primary = Color(0xFF00C853),
        onPrimary = Color(0xFF00210E),
        complementary = Color(0xFFD500F9),
        text = Color(0xFFE8FFF1),
        textSecondary = Color(0xFF86B89A),
        backgroundGradient = listOf(Color(0xFF03140B), Color(0xFF0B3D22), Color(0xFF03140B)),
        visualizerGradient = listOf(Color(0xFF00692C), Color(0xFF00C853), Color(0xFFB9F6CA), Color(0xFFD500F9)),
    )

    /** Modo AMARILLO: amarillos/dorados + violeta complementario. */
    val YELLOW = AppPalette(
        key = "yellow", name = "Amarillo", isDark = true,
        background = Color(0xFF141204),
        surface = Color(0xFF25210A),
        rowEven = Color(0xFF1A1706),
        rowOdd = Color(0xFF29240C),
        primary = Color(0xFFFFD600),
        onPrimary = Color(0xFF1F1A00),
        complementary = Color(0xFF7C4DFF),
        text = Color(0xFFFFFBE6),
        textSecondary = Color(0xFFC9BE85),
        backgroundGradient = listOf(Color(0xFF141204), Color(0xFF3D3409), Color(0xFF141204)),
        visualizerGradient = listOf(Color(0xFFFF8F00), Color(0xFFFFD600), Color(0xFFFFF59D), Color(0xFF7C4DFF)),
    )

    /** Modo ROSA: rosas/fucsias + turquesa complementario. */
    val PINK = AppPalette(
        key = "pink", name = "Rosa", isDark = true,
        background = Color(0xFF1A0612),
        surface = Color(0xFF2C0B1F),
        rowEven = Color(0xFF210817),
        rowOdd = Color(0xFF320E24),
        primary = Color(0xFFFF4FA3),
        onPrimary = Color(0xFF2A0016),
        complementary = Color(0xFF00E5B0),
        text = Color(0xFFFFEEF6),
        textSecondary = Color(0xFFD69BB8),
        backgroundGradient = listOf(Color(0xFF1A0612), Color(0xFF4D1235), Color(0xFF1A0612)),
        visualizerGradient = listOf(Color(0xFFC2185B), Color(0xFFFF4FA3), Color(0xFFFFB3D6), Color(0xFF00E5B0)),
    )

    /** Catálogo completo, en el orden en que se muestra en Ajustes. */
    val ALL: List<AppPalette> = listOf(DARK, LIGHT, RED, BLUE, GREEN, YELLOW, PINK)

    /** Busca por clave; si no existe (ej. tema borrado), vuelve al oscuro. */
    fun byKey(key: String): AppPalette = ALL.firstOrNull { it.key == key } ?: DARK

    /**
     * Igual que [byKey], pero también resuelve el tema "Personalizado"
     * usando los colores guardados por el usuario.
     */
    fun resolve(key: String, customColors: List<Color>): AppPalette =
        if (key == Settings.CUSTOM_THEME) custom(customColors) else byKey(key)

    // -----------------------------------------------------------------
    // Tema PERSONALIZADO: el usuario elige 5 colores y el resto se calcula.
    // -----------------------------------------------------------------

    /** Nombre de cada uno de los 5 colores, en orden. */
    val CUSTOM_SLOTS = listOf("Fondo", "Paneles", "Principal", "Acento", "Texto")

    /** Colores con los que arranca el editor (los del tema oscuro). */
    val CUSTOM_DEFAULTS: List<Color> =
        listOf(DARK.background, DARK.surface, DARK.primary, DARK.complementary, DARK.text)

    /**
     * MODO ALEATORIO: genera 5 colores al azar que combinan entre sí.
     *
     * No son 5 colores sueltos (quedaría ilegible). La receta es:
     *  1. Se elige un tono base al azar (0..360 en el círculo cromático).
     *  2. Se decide si el tema es oscuro (75 % de las veces) o claro.
     *  3. Fondo y paneles: el tono base, muy oscuro (o muy claro) y poco intenso.
     *  4. Principal: el tono base, intenso y brillante.
     *  5. Acento: un tono "que combina" con el base: complementario (opuesto),
     *     triádico (a 120°) o análogo (vecino, a 40°).
     *  6. Texto: casi blanco (tema oscuro) o casi negro (tema claro), así
     *     siempre se lee bien sobre el fondo.
     *
     * @param random generador de números al azar (se puede fijar en pruebas).
     * @return lista [fondo, paneles, principal, acento, texto].
     */
    fun randomCustomColors(random: Random = Random.Default): List<Color> {
        fun between(min: Float, max: Float) = min + random.nextFloat() * (max - min)

        val hue = random.nextFloat() * 360f
        val dark = random.nextFloat() < 0.75f
        val accentHue = (hue + listOf(180f, 120f, 240f, 40f, -40f).random(random) + 360f) % 360f

        val bgSat = if (dark) between(0.35f, 0.6f) else between(0.04f, 0.12f)
        val bgVal = if (dark) between(0.06f, 0.11f) else between(0.95f, 0.99f)
        val background = Color.hsv(hue, bgSat, bgVal)
        val panel = if (dark) Color.hsv(hue, bgSat, bgVal + between(0.06f, 0.1f))
        else Color.hsv(hue, between(0.02f, 0.06f), 1f)
        val primary = readableOn(background, dark, hue, between(0.65f, 0.9f), if (dark) between(0.85f, 1f) else between(0.55f, 0.72f))
        val accent = readableOn(background, dark, accentHue, between(0.6f, 0.9f), if (dark) between(0.85f, 1f) else between(0.6f, 0.8f))
        val text = if (dark) Color.hsv(hue, between(0.02f, 0.08f), between(0.96f, 1f))
        else Color.hsv(hue, between(0.15f, 0.3f), between(0.1f, 0.16f))
        return listOf(background, panel, primary, accent, text)
    }

    /**
     * Ajusta un color hasta que se distinga bien sobre el fondo (contraste
     * 3 o más, lo recomendado para íconos y botones). Ej.: un azul puro
     * sobre negro se ve apagado → se le baja la intensidad (se aclara).
     * En temas claros, en cambio, se oscurece.
     */
    private fun readableOn(background: Color, dark: Boolean, hue: Float, sat: Float, value: Float): Color {
        var s = sat
        var v = value
        var color = Color.hsv(hue, s, v)
        repeat(20) {
            if (contrast(color, background) >= 3f) return color
            if (dark) s = (s - 0.05f).coerceAtLeast(0f) else v = (v - 0.04f).coerceAtLeast(0f)
            color = Color.hsv(hue, s, v)
        }
        return color
    }

    /** Relación de contraste WCAG (1 = iguales, 21 = blanco sobre negro). */
    fun contrast(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return maxOf(la, lb) / minOf(la, lb)
    }

    /**
     * Arma una paleta completa a partir de 5 colores:
     * [fondo, paneles, principal, acento, texto].
     * Los colores que faltan (filas alternadas, texto secundario, degradés,
     * texto sobre el principal) se mezclan a partir de esos 5.
     */
    fun custom(colors: List<Color>): AppPalette {
        val c = if (colors.size == 5) colors else CUSTOM_DEFAULTS
        val (bg, panel, primary, accent, text) = c
        return AppPalette(
            key = Settings.CUSTOM_THEME, name = "Personalizado",
            isDark = bg.luminance() < 0.5f,
            background = bg,
            surface = panel,
            rowEven = lerp(bg, panel, 0.35f),
            rowOdd = lerp(bg, panel, 0.8f),
            primary = primary,
            // Texto sobre el botón principal: negro o blanco según qué se lea mejor.
            onPrimary = if (primary.luminance() > 0.45f) Color(0xFF111111) else Color.White,
            complementary = accent,
            text = text,
            textSecondary = lerp(text, bg, 0.4f),
            backgroundGradient = listOf(bg, lerp(bg, primary, 0.22f), bg),
            visualizerGradient = listOf(
                lerp(primary, Color.Black, 0.35f), primary, lerp(primary, Color.White, 0.45f), accent,
            ),
        )
    }
}
