package com.reproductor.musica.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.ui.theme.LocalPalette
import kotlin.math.ceil
import kotlin.math.floor

/**
 * =====================================================================
 * Fondo de MOSAICO musical + paneles de VIDRIO (efecto borroso)
 * =====================================================================
 * - [MusicMosaic] dibuja el fondo: el degradé del tema + figuras musicales
 *   muy suaves (notas, discos, auriculares, piano...) repartidas en una
 *   grilla. Cada casilla elige figura, tamaño, giro y desplazamiento de
 *   forma pseudoaleatoria pero FIJA (no "baila" al redibujar).
 * - [GlassPanel] es el recuadro translúcido que agrupa secciones. En
 *   Android 12+ vuelve a dibujar el fondo que tiene detrás y lo desenfoca
 *   (vidrio esmerilado). En versiones anteriores Android no permite
 *   desenfocar, así que queda solo translúcido.
 *
 * TIP: para cambiar las figuras del mosaico, editá [MOSAIC_ICONS].
 *      Para que se noten más o menos, cambiá el alpha en [rememberMusicMosaic].
 */

/** Figuras del mosaico (íconos de Material). */
private val MOSAIC_ICONS = listOf(
    Icons.Filled.MusicNote, Icons.Filled.Album, Icons.Filled.Headphones,
    Icons.Filled.Piano, Icons.Filled.GraphicEq, Icons.Filled.Audiotrack,
    Icons.Filled.Mic, Icons.Filled.Radio, Icons.Filled.Speaker,
    Icons.Filled.LibraryMusic, Icons.AutoMirrored.Filled.QueueMusic,
)

/** Forma de todos los recuadros. */
val PanelShape = RoundedCornerShape(22.dp)

/** Mosaico de la pantalla actual (lo usan los paneles para el efecto vidrio). */
val LocalMosaic = staticCompositionLocalOf<MusicMosaic?> { null }

@Stable
class MusicMosaic internal constructor(
    private val painters: List<Painter>,
    private val tint: Color,
    private val seed: Int,
    private val cellPx: Float,
    private val iconPx: Float,
    private val gradient: List<Color>,
) {
    /** Tamaño y posición de la pantalla (los fija GradientScreen). */
    var screenSize by mutableStateOf(Size.Zero)
    var screenOrigin by mutableStateOf(Offset.Zero)

    /**
     * Dibuja el fondo completo (degradé + figuras) tal como se ve en la
     * pantalla, empezando en [origin] (posición de esta zona en la pantalla).
     */
    fun DrawScope.drawBackground(origin: Offset) {
        val h = if (screenSize.height > 0f) screenSize.height else size.height
        drawRect(Brush.verticalGradient(gradient, startY = -origin.y, endY = h - origin.y))
        drawFigures(origin)
    }

    private fun DrawScope.drawFigures(origin: Offset) {
        if (painters.isEmpty()) return
        val filter = ColorFilter.tint(tint)
        // Solo las casillas que caen dentro de esta zona (+1 de margen).
        val c0 = floor(origin.x / cellPx).toInt() - 1
        val c1 = ceil((origin.x + size.width) / cellPx).toInt() + 1
        val r0 = floor(origin.y / cellPx).toInt() - 1
        val r1 = ceil((origin.y + size.height) / cellPx).toInt() + 1
        for (r in r0..r1) for (c in c0..c1) {
            val h = hash(c, r, seed)
            val painter = painters[(h and 0x7FFFFFFF) % painters.size]
            val scale = 0.6f + ((h ushr 8) and 0xFF) / 255f * 0.6f
            val rotation = ((h ushr 16) and 0xFF) / 255f * 60f - 30f
            val jx = (((h ushr 24) and 0x0F) / 15f - 0.5f) * cellPx * 0.35f
            val jy = (((h ushr 28) and 0x0F) / 15f - 0.5f) * cellPx * 0.35f
            val brick = if (r % 2 != 0) cellPx / 2f else 0f   // filas desfasadas, como ladrillos
            val s = iconPx * scale
            val x = c * cellPx + cellPx / 2f + brick + jx - origin.x - s / 2f
            val y = r * cellPx + cellPx / 2f + jy - origin.y - s / 2f
            withTransform({
                translate(x, y)
                rotate(rotation, pivot = Offset(s / 2f, s / 2f))
            }) {
                with(painter) { draw(Size(s, s), alpha = 1f, colorFilter = filter) }
            }
        }
    }

    /** Número "aleatorio" fijo para cada casilla (mismo resultado siempre). */
    private fun hash(x: Int, y: Int, s: Int): Int {
        var h = x * 374761393 + y * 668265263 + s * 1442695041
        h = (h xor (h ushr 13)) * 1274126177
        return h xor (h ushr 16)
    }
}

/**
 * Crea el mosaico con los colores del tema actual.
 * @param seed cambia la distribución de figuras (cada pantalla usa uno distinto).
 */
@Composable
fun rememberMusicMosaic(seed: Int): MusicMosaic {
    val palette = LocalPalette.current
    val density = LocalDensity.current
    val painters = MOSAIC_ICONS.map { rememberVectorPainter(it) }
    return remember(palette, seed, density) {
        MusicMosaic(
            painters = painters,
            tint = palette.text.copy(alpha = if (palette.isDark) 0.06f else 0.08f),
            seed = seed,
            cellPx = with(density) { 76.dp.toPx() },
            iconPx = with(density) { 30.dp.toPx() },
            gradient = palette.backgroundGradient,
        )
    }
}

/**
 * Recuadro translúcido con borde suave (efecto vidrio) para agrupar
 * secciones de la interfaz.
 *
 * El tamaño lo decide [modifier] (ej. fillMaxWidth, weight(1f)): el
 * contenido ocupa todo el recuadro.
 *
 * @param title título opcional arriba del contenido.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    title: String? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalPalette.current
    val mosaic = LocalMosaic.current
    // Posición del panel en la pantalla: solo se lee al DIBUJAR, así que
    // al desplazarse (scroll) se redibuja sin recomponer.
    val origin = remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier
            .onGloballyPositioned {
                origin.value = it.positionInWindow() - (mosaic?.screenOrigin ?: Offset.Zero)
            }
            .clip(PanelShape),
        propagateMinConstraints = true,
    ) {
        // Capa desenfocada: el mismo fondo que hay detrás, borroso (Android 12+).
        if (mosaic != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Box(
                Modifier
                    .matchParentSize()
                    .blur(18.dp)
                    .drawBehind { with(mosaic) { drawBackground(origin.value) } }
            )
        }
        Column(
            Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(palette.surface.copy(alpha = 0.58f), palette.surface.copy(alpha = 0.36f))
                    )
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(palette.text.copy(alpha = 0.26f), palette.text.copy(alpha = 0.06f))),
                    PanelShape,
                )
                .padding(contentPadding),
            horizontalAlignment = horizontalAlignment,
        ) {
            if (title != null) PanelTitle(title)
            content()
        }
    }
}

/** Título chico de un recuadro. */
@Composable
fun PanelTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        color = LocalPalette.current.textSecondary,
        fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp,
        modifier = modifier.padding(bottom = 8.dp),
    )
}
