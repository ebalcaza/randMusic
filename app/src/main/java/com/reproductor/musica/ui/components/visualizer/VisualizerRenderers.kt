package com.reproductor.musica.ui.components.visualizer

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.reproductor.musica.domain.model.VisualizerMode
import com.reproductor.musica.ui.theme.AppPalette
import kotlin.math.PI
import kotlin.math.sin

/**
 * =====================================================================
 * Renderers del visualizador (patrón STRATEGY)
 * =====================================================================
 * Cada forma de dibujar la música es una "estrategia" que implementa
 * [VisualizerRenderer]. La vista elige la estrategia según el modo
 * (ondas / barras) sin saber cómo dibuja cada una.
 *
 * TIP: para agregar un visualizador nuevo (ej. círculo pulsante):
 *   1) agregá un valor en VisualizerMode (domain/model/Settings.kt)
 *   2) creá un `object CircleRenderer : VisualizerRenderer { ... }`
 *   3) registralo en [VisualizerRenderers.forMode].
 */

/** Datos ya suavizados listos para dibujar. */
class VisualizerData(
    /** Forma de onda (-1..1). Vacía si no hay datos (pausa / sin permiso). */
    val waveform: FloatArray,
    /** Barras (0..1), de graves a agudos. */
    val bars: FloatArray,
    /** Fase animada 0..1 para la animación en reposo. */
    val idlePhase: Float,
)

/** Contrato de la estrategia de dibujo. */
interface VisualizerRenderer {
    fun DrawScope.render(data: VisualizerData, palette: AppPalette)
}

/** Ondas: una línea que sigue la forma de onda real del audio, con brillo. */
object WaveRenderer : VisualizerRenderer {
    private const val POINTS = 128

    override fun DrawScope.render(data: VisualizerData, palette: AppPalette) {
        val midY = size.height / 2
        val brush = Brush.horizontalGradient(palette.visualizerGradient)
        val hasSignal = data.waveform.isNotEmpty() && data.waveform.any { it != 0f }

        // Valor de la onda en el punto i (real o una onda suave de reposo).
        fun sample(i: Int): Float =
            if (hasSignal) {
                val idx = (i.toFloat() / POINTS * data.waveform.size).toInt().coerceIn(0, data.waveform.lastIndex)
                data.waveform[idx]
            } else {
                0.12f * sin((i.toFloat() / POINTS * 4 * PI + data.idlePhase * 2 * PI)).toFloat()
            }

        // Dibujamos 3 capas: brillo ancho y tenue, espejo, y la línea principal.
        listOf(Triple(1.6f, 14f, 0.18f), Triple(-0.8f, 4f, 0.35f), Triple(1f, 5f, 1f))
            .forEach { (amp, width, alpha) ->
                val path = Path()
                for (i in 0..POINTS) {
                    val x = size.width * i / POINTS
                    val y = midY + sample(i.coerceAtMost(POINTS - 1)) * midY * 0.9f * amp
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, brush, alpha = alpha, style = Stroke(width = width, cap = StrokeCap.Round))
            }
    }
}

/** Barras: espectro de frecuencias (graves a la izquierda) con reflejo. */
object BarsRenderer : VisualizerRenderer {
    private const val IDLE_BARS = 32

    override fun DrawScope.render(data: VisualizerData, palette: AppPalette) {
        val values = if (data.bars.isNotEmpty() && data.bars.any { it > 0.01f }) data.bars
        else FloatArray(IDLE_BARS) { i -> // animación de reposo
            0.06f + 0.05f * (1 + sin(i * 0.5 + data.idlePhase * 2 * PI).toFloat())
        }
        val count = values.size
        val slot = size.width / count
        val barWidth = slot * 0.7f
        val baseY = size.height * 0.78f // línea base; debajo va el reflejo
        val brush = Brush.verticalGradient(palette.visualizerGradient.reversed(), startY = 0f, endY = baseY)

        values.forEachIndexed { i, v ->
            val h = (v.coerceIn(0.02f, 1f)) * baseY
            val x = i * slot + (slot - barWidth) / 2
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, baseY - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2),
            )
            // Reflejo tenue hacia abajo.
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, baseY + 4f),
                size = Size(barWidth, h * 0.25f),
                cornerRadius = CornerRadius(barWidth / 2),
                alpha = 0.25f,
            )
        }
    }
}

/** Registro: modo → estrategia. */
object VisualizerRenderers {
    fun forMode(mode: VisualizerMode): VisualizerRenderer? = when (mode) {
        VisualizerMode.WAVE -> WaveRenderer
        VisualizerMode.BARS -> BarsRenderer
        VisualizerMode.ALBUM_ART -> null // no se dibuja: se muestra la portada
    }
}
