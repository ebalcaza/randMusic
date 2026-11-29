package com.reproductor.musica.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.reproductor.musica.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.domain.model.RepeatMode
import com.reproductor.musica.domain.model.VisualizerFrame
import com.reproductor.musica.domain.model.VisualizerMode
import com.reproductor.musica.ui.components.AppTopBar
import com.reproductor.musica.ui.components.GlassPanel
import com.reproductor.musica.ui.components.GradientScreen
import com.reproductor.musica.ui.components.formatDuration
import com.reproductor.musica.ui.components.visualizer.VisualizerView
import com.reproductor.musica.ui.theme.LocalPalette
import com.reproductor.musica.ui.theme.accentBrush
import kotlinx.coroutines.flow.Flow

/** Espacio vertical entre recuadros. */
private val PANEL_GAP = 12.dp

/** A dónde puede navegar la vista principal (la decide AppNavHost). */
class PlayerNavigation(
    val toSongs: () -> Unit,
    val toAlbums: () -> Unit,
    val toArtists: () -> Unit,
    val toGenres: () -> Unit,
    val toPlaylists: () -> Unit,
    val toEqualizer: () -> Unit,
    val toThemes: () -> Unit,
    val toDonate: () -> Unit,
    val toVideos: () -> Unit,
)

/**
 * =====================================================================
 * PlayerScreen — VISTA PRINCIPAL
 * =====================================================================
 * De arriba hacia abajo:
 *  1. Barra superior (tema de colores, ecualizador, colaborar ♥).
 *  2. Visualizador: ondas / barras / portada (con selector).
 *  3. Título y artista.
 *  4. Barra de progreso con tiempos.
 *  5. Controles: retroceder, anterior, play/pausa, siguiente, adelantar;
 *     aleatorio, stop, repetir.
 *  6. Volumen.
 *  7. Navegación a las formas de ver la música (+ Videos, fix3).
 *
 * Es una función "sin estado": recibe todo por parámetro y avisa las
 * acciones al ViewModel. Así se puede previsualizar y probar fácilmente.
 */
@Composable
fun PlayerScreen(
    vm: PlayerViewModel,
    state: PlayerUiState,
    frames: Flow<VisualizerFrame>?,
    canVisualize: Boolean,
    onRequestVisualizerPermission: () -> Unit,
    nav: PlayerNavigation,
) {
    val palette = LocalPalette.current
    val playback = state.playback
    val now = playback.nowPlaying

    GradientScreen {
        AppTopBar(title = stringResource(R.string.app_name)) {
            IconButton(onClick = nav.toDonate) { Icon(Icons.Default.Favorite, "Colaborar", tint = palette.complementary) }
            IconButton(onClick = nav.toThemes) { Icon(Icons.Default.Palette, "Temas", tint = palette.text) }
            IconButton(onClick = nav.toEqualizer) { Icon(Icons.Default.Equalizer, "Ecualizador", tint = palette.text) }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ---------- 2. Visualizador (recuadro 1) ----------
            GlassPanel(
                Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.background.copy(alpha = 0.35f))
                        .padding(10.dp),
                ) {
                    VisualizerView(
                        mode = state.visualizerMode,
                        frames = if (canVisualize) frames else null,
                        artUri = now?.artUri,
                    )
                }
                Row(
                    Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VisualizerMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.visualizerMode == mode,
                            onClick = { vm.onVisualizerModeChange(mode) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primary,
                                selectedLabelColor = palette.onPrimary,
                                labelColor = palette.textSecondary,
                            ),
                        )
                    }
                }
                if (!canVisualize && state.visualizerMode != VisualizerMode.ALBUM_ART) {
                    TextButton(onClick = onRequestVisualizerPermission) {
                        Text("Permitir que las ondas sigan la música", color = palette.complementary, fontSize = 12.sp)
                    }
                }
            }

            // ---------- 3 y 4. Canción actual + progreso (recuadro 2) ----------
            Spacer(Modifier.height(PANEL_GAP))
            GlassPanel(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    now?.title ?: "Elegí una canción",
                    color = palette.text, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
                Text(
                    now?.let { "${it.artist} · ${it.album}" } ?: "Explorá tu música abajo",
                    color = palette.textSecondary, fontSize = 14.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                ProgressBar(
                    positionMs = playback.positionMs,
                    durationMs = playback.durationMs,
                    onSeek = vm::onSeek,
                )
            }

            // ---------- 5 y 6. Controles + volumen (recuadro 3) ----------
            Spacer(Modifier.height(PANEL_GAP))
            GlassPanel(
                Modifier.fillMaxWidth(),
                title = "Controles",
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ControlButton(Icons.Default.FastRewind, "Retroceder 10 s", onClick = vm::onRewind)
                    ControlButton(Icons.Default.SkipPrevious, "Anterior", size = 40, onClick = vm::onPrevious)
                    // Botón principal con degradé principal → complementario.
                    Box(
                        Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(palette.accentBrush),
                        contentAlignment = Alignment.Center,
                    ) {
                        IconButton(onClick = vm::onPlayPause, modifier = Modifier.size(72.dp)) {
                            Icon(
                                if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                if (playback.isPlaying) "Pausa" else "Reproducir",
                                tint = palette.onPrimary, modifier = Modifier.size(42.dp),
                            )
                        }
                    }
                    ControlButton(Icons.Default.SkipNext, "Siguiente", size = 40, onClick = vm::onNext)
                    ControlButton(Icons.Default.FastForward, "Adelantar 10 s", onClick = vm::onForward)
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ControlButton(
                        Icons.Default.Shuffle, "Aleatorio",
                        tint = if (playback.shuffleEnabled) palette.primary else palette.textSecondary,
                        onClick = vm::onToggleShuffle,
                    )
                    ControlButton(Icons.Default.Stop, "Detener", onClick = vm::onStop)
                    ControlButton(
                        if (playback.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        playback.repeatMode.label,
                        tint = if (playback.repeatMode == RepeatMode.OFF) palette.textSecondary else palette.primary,
                        onClick = vm::onCycleRepeat,
                    )
                }
                Text(
                    buildString {
                        append(if (playback.shuffleEnabled) "Aleatorio activado" else "Orden normal")
                        append(" · ").append(playback.repeatMode.label)
                    },
                    color = palette.textSecondary, fontSize = 12.sp,
                )
                // Separador fino entre los botones y el volumen.
                Box(
                    Modifier
                        .padding(vertical = 10.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.text.copy(alpha = 0.10f))
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.VolumeDown, "Volumen", tint = palette.textSecondary)
                    Slider(
                        value = state.volume.current.toFloat(),
                        onValueChange = { vm.onVolumeChange(it.toInt()) },
                        valueRange = 0f..state.volume.max.toFloat().coerceAtLeast(1f),
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.complementary,
                            activeTrackColor = palette.complementary,
                            inactiveTrackColor = palette.rowOdd,
                        ),
                    )
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = palette.textSecondary)
                }
            }

            // ---------- 7. Navegación a la biblioteca (recuadro 4) ----------
            Spacer(Modifier.height(PANEL_GAP))
            GlassPanel(Modifier.fillMaxWidth(), title = "Tu música") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NavTile(Icons.Default.LibraryMusic, "Canciones", nav.toSongs, Modifier.weight(1f), 0)
                    NavTile(Icons.Default.Album, "Álbumes", nav.toAlbums, Modifier.weight(1f), 1)
                    NavTile(Icons.Default.Person, "Artistas", nav.toArtists, Modifier.weight(1f), 2)
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NavTile(Icons.Default.Category, "Géneros", nav.toGenres, Modifier.weight(1f), 3)
                    NavTile(Icons.AutoMirrored.Filled.QueueMusic, "Mis listas", nav.toPlaylists, Modifier.weight(1f), 4)
                    NavTile(Icons.Default.VideoLibrary, "Videos", nav.toVideos, Modifier.weight(1f), 5)
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth()) {
                    NavTile(Icons.Default.Favorite, "Colaborar", nav.toDonate, Modifier.weight(1f), 6)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Barra de progreso arrastrable. Mientras el usuario arrastra, se muestra
 * la posición elegida; al soltar, recién se mueve la canción.
 */
@Composable
private fun ProgressBar(positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
    val palette = LocalPalette.current
    var dragging by remember { mutableStateOf<Float?>(null) }
    val max = durationMs.coerceAtLeast(1).toFloat()
    val shown = dragging ?: positionMs.toFloat().coerceIn(0f, max)

    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Slider(
            value = shown,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { onSeek(it.toLong()) }
                dragging = null
            },
            valueRange = 0f..max,
            enabled = durationMs > 0,
            colors = SliderDefaults.colors(
                thumbColor = palette.primary,
                activeTrackColor = palette.primary,
                inactiveTrackColor = palette.rowOdd,
            ),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(shown.toLong()), color = palette.textSecondary, fontSize = 12.sp)
            Text(formatDuration(durationMs), color = palette.textSecondary, fontSize = 12.sp)
        }
    }
}

/** Botón de control redondo con ícono. */
@Composable
private fun ControlButton(
    icon: ImageVector,
    description: String,
    size: Int = 30,
    tint: Color = LocalPalette.current.text,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size((size + 22).dp)) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(size.dp))
    }
}

/**
 * Botón de navegación a una vista de la biblioteca.
 * Alterna el color de fondo como el resto de las listas.
 */
@Composable
private fun NavTile(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier, index: Int) {
    val palette = LocalPalette.current
    // Translúcido para que se integre con el recuadro de vidrio.
    val bg = (if (index % 2 == 0) palette.rowOdd else palette.surface).copy(alpha = 0.55f)
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(bg, bg.copy(alpha = 0.25f))))
            .border(1.dp, palette.text.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, label, tint = palette.primary, modifier = Modifier.padding(bottom = 4.dp))
        Text(label, color = palette.text, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
    }
}
