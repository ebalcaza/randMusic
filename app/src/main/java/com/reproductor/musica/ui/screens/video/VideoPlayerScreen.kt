package com.reproductor.musica.ui.screens.video

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.SurfaceView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.reproductor.musica.domain.model.VideoPlaybackState
import com.reproductor.musica.player.video.VideoSurfaceBinder
import com.reproductor.musica.ui.components.formatDuration
import com.reproductor.musica.ui.theme.LocalPalette
import kotlinx.coroutines.delay

/** Segundos que quedan visibles los controles mientras el video avanza. */
private const val CONTROLS_TIMEOUT_MS = 3_000L

/**
 * =====================================================================
 * VideoPlayerScreen — reproductor de video a pantalla completa (fix3)
 * =====================================================================
 *  - Fondo negro, imagen con su proporción real (sin deformar).
 *  - Toque: muestra/oculta los controles (se ocultan solos a los 3 s).
 *  - Doble toque a la izquierda/derecha: -10 s / +10 s.
 *  - Arriba: volver, título, velocidad (0.5x…2x), repetir, girar pantalla.
 *  - Centro: anterior, -10 s, play/pausa, +10 s, siguiente.
 *  - Abajo: barra de progreso arrastrable con tiempos.
 *  - Gira sola a horizontal si el video es horizontal (el botón ⟳ cambia).
 *  - Oculta las barras del sistema; al salir restaura todo y libera el video.
 *  - Si la app pasa a segundo plano, el video se pausa.
 *
 * @param surface dónde dibuja el video el módulo :player (SurfaceView).
 */
@Composable
fun VideoPlayerScreen(
    state: VideoPlaybackState,
    surface: VideoSurfaceBinder,
    vm: VideoViewModel,
    onBack: () -> Unit,
) {
    val palette = LocalPalette.current
    val activity = LocalContext.current.findActivity()
    val view = LocalView.current

    // ---------- Pantalla completa + restaurar al salir ----------
    DisposableEffect(Unit) {
        val window = activity?.window
        val insets = window?.let { WindowCompat.getInsetsController(it, view) }
        insets?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insets?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            insets?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            vm.onClosePlayer()
        }
    }

    // ---------- Pausar si la app se va a segundo plano ----------
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) vm.onPause() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // ---------- Orientación: automática según el video, o la elegida con ⟳ ----------
    var manualLandscape by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val videoIsLandscape = state.videoWidth > state.videoHeight
    LaunchedEffect(manualLandscape, videoIsLandscape, state.videoWidth) {
        if (state.videoWidth == 0 && manualLandscape == null) return@LaunchedEffect
        val landscape = manualLandscape ?: videoIsLandscape
        activity?.requestedOrientation =
            if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    // ---------- Controles que se ocultan solos ----------
    var controlsVisible by remember { mutableStateOf(true) }
    var touchTick by remember { mutableIntStateOf(0) } // cada interacción reinicia el contador
    LaunchedEffect(controlsVisible, state.isPlaying, touchTick) {
        if (controlsVisible && state.isPlaying) {
            delay(CONTROLS_TIMEOUT_MS)
            controlsVisible = false
        }
    }
    val touched: () -> Unit = { touchTick++ }

    // Aviso breve del doble toque ("-10 s" / "+10 s").
    var seekHint by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(seekHint) {
        if (seekHint != null) { delay(700); seekHint = null }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible; touched() },
                    onDoubleTap = { offset ->
                        val forward = offset.x > size.width / 2
                        vm.onSeekBy(if (forward) VideoViewModel.SEEK_STEP_MS else -VideoViewModel.SEEK_STEP_MS)
                        seekHint = if (forward) "+10 s" else "-10 s"
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        // ---------- Imagen del video ----------
        AndroidView(
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    keepScreenOn = true // la pantalla no se apaga mientras se ve el video
                    surface.setSurfaceView(this)
                }
            },
            onRelease = { surface.setSurfaceView(null) },
            modifier = Modifier.aspectRatio(state.aspectRatio),
        )

        if (state.isBuffering) CircularProgressIndicator(color = palette.primary)

        seekHint?.let {
            Text(
                it, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }

        state.error?.let { msg ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                Text(msg, color = Color.White, textAlign = TextAlign.Center)
                if (state.hasNext) TextButton(onClick = vm::onNext) { Text("Ver el siguiente", color = palette.primary) }
            }
        }

        // ---------- Controles ----------
        AnimatedVisibility(
            visible = controlsVisible || !state.isPlaying,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Controls(
                state = state,
                vm = vm,
                onBack = onBack,
                onRotate = {
                    val current = manualLandscape ?: videoIsLandscape
                    manualLandscape = !current
                },
                touched = touched,
            )
        }
    }
}

/** Capa de controles semitransparente encima del video. */
@Composable
private fun Controls(
    state: VideoPlaybackState,
    vm: VideoViewModel,
    onBack: () -> Unit,
    onRotate: () -> Unit,
    touched: () -> Unit,
) {
    val palette = LocalPalette.current
    // Cada botón avisa "me tocaron" para que los controles no se oculten enseguida.
    fun act(block: () -> Unit): () -> Unit = { block(); touched() }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .safeDrawingPadding(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // ---- Arriba ----
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = Color.White) }
            Text(
                state.current?.title.orEmpty(),
                color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            TextButton(onClick = act(vm::onCycleSpeed)) {
                Text(speedLabel(state.speed), color = if (state.speed == 1f) Color.White else palette.primary)
            }
            IconButton(onClick = act(vm::onToggleRepeat)) {
                Icon(
                    if (state.repeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat,
                    if (state.repeatOne) "Repetir video: sí" else "Repetir video: no",
                    tint = if (state.repeatOne) palette.primary else Color.White,
                )
            }
            IconButton(onClick = act(onRotate)) { Icon(Icons.Default.ScreenRotation, "Girar pantalla", tint = Color.White) }
        }

        // ---- Centro ----
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ControlIcon(Icons.Default.SkipPrevious, "Anterior", enabled = true, onClick = act(vm::onPrevious))
            ControlIcon(Icons.Default.Replay10, "Retroceder 10 s", onClick = act { vm.onSeekBy(-VideoViewModel.SEEK_STEP_MS) })
            IconButton(
                onClick = act(vm::onPlayPause),
                modifier = Modifier.size(76.dp).background(palette.primary.copy(alpha = 0.9f), CircleShape),
            ) {
                Icon(
                    if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    if (state.isPlaying) "Pausa" else "Reproducir",
                    tint = palette.onPrimary, modifier = Modifier.size(44.dp),
                )
            }
            ControlIcon(Icons.Default.Forward10, "Adelantar 10 s", onClick = act { vm.onSeekBy(VideoViewModel.SEEK_STEP_MS) })
            ControlIcon(Icons.Default.SkipNext, "Siguiente", enabled = state.hasNext, onClick = act(vm::onNext))
        }

        // ---- Abajo: progreso ----
        SeekBar(state, onSeek = vm::onSeek, touched = touched)
    }
}

@Composable
private fun SeekBar(state: VideoPlaybackState, onSeek: (Long) -> Unit, touched: () -> Unit) {
    val palette = LocalPalette.current
    var dragging by remember { mutableStateOf<Float?>(null) }
    val max = state.durationMs.coerceAtLeast(1).toFloat()
    val shown = dragging ?: state.positionMs.toFloat().coerceIn(0f, max)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(formatDuration(shown.toLong()), color = Color.White, fontSize = 12.sp)
        Slider(
            value = shown,
            onValueChange = { dragging = it; touched() },
            onValueChangeFinished = {
                dragging?.let { onSeek(it.toLong()) }
                dragging = null
            },
            valueRange = 0f..max,
            enabled = state.durationMs > 0,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            colors = SliderDefaults.colors(
                thumbColor = palette.primary,
                activeTrackColor = palette.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.3f),
            ),
        )
        Text(formatDuration(state.durationMs), color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun ControlIcon(icon: ImageVector, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(56.dp)) {
        Icon(
            icon, description,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(34.dp),
        )
    }
}

/** 1f → "1x", 1.25f → "1.25x", 0.5f → "0.5x". */
private fun speedLabel(speed: Float): String =
    (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0')) + "x"

/** Busca la Activity detrás de un Context de Compose. */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
