package com.reproductor.musica.ui.components.visualizer

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.flowWithLifecycle
import com.reproductor.musica.domain.model.VisualizerFrame
import com.reproductor.musica.domain.model.VisualizerMode
import com.reproductor.musica.ui.components.AlbumArt
import com.reproductor.musica.ui.theme.LocalPalette
import kotlinx.coroutines.flow.Flow
import kotlin.math.max

/**
 * Área de visualización de la vista de reproducción:
 *  - Ondas o Barras que se mueven con la música, o
 *  - la portada del álbum (o el CD predeterminado si no tiene).
 *
 * @param frames flujo de datos de audio; null si no hay permiso de
 *               RECORD_AUDIO (entonces se dibuja la animación de reposo).
 */
@Composable
fun VisualizerView(
    mode: VisualizerMode,
    frames: Flow<VisualizerFrame>?,
    artUri: String?,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current

    // Animación lenta usada cuando no hay audio (pausa / sin permiso).
    val idlePhase by rememberInfiniteTransition(label = "idle").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )

    // Último cuadro recibido: forma de onda (-1..1) y altura de cada barra (0..1).
    // Al cambiar, el Canvas de abajo se redibuja solo (unas 10 veces por segundo).
    var wave by remember { mutableStateOf(FloatArray(0)) }
    var bars by remember { mutableStateOf(FloatArray(0)) }

    // Recolecta los datos SOLO mientras la pantalla está visible y el modo los usa.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val needsAudio = mode != VisualizerMode.ALBUM_ART && frames != null
    LaunchedEffect(frames, needsAudio, lifecycle) {
        if (!needsAudio || frames == null) {
            wave = FloatArray(0); bars = FloatArray(0)
            return@LaunchedEffect
        }
        frames.flowWithLifecycle(lifecycle).collect { f ->
            wave = f.waveform
            // Suavizado: las barras suben rápido y bajan despacio (se ve más fluido).
            val prev = bars
            bars = FloatArray(f.spectrum.size) { i -> max(f.spectrum[i], prev.getOrElse(i) { 0f } * 0.82f) }
        }
    }

    // Crossfade: al cambiar de modo (Ondas / Barras / Portada) hace un fundido suave.
    // Patrón STRATEGY: cada modo tiene su "renderer" que sabe dibujarse;
    // la portada no tiene renderer (null) y se muestra como imagen.
    Crossfade(targetState = mode, label = "visualizer", modifier = modifier) { m ->
        val renderer = VisualizerRenderers.forMode(m)
        if (renderer == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AlbumArt(
                    artUri, size = null, cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f),
                )
            }
        } else {
            Canvas(Modifier.fillMaxSize()) {
                with(renderer) { render(VisualizerData(wave, bars, idlePhase), palette) }
            }
        }
    }
}
