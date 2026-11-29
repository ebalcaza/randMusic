package com.reproductor.musica.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.domain.model.PlaybackState
import com.reproductor.musica.ui.theme.LocalPalette

/**
 * Mini reproductor que aparece abajo en las pantallas de listas.
 * Al tocarlo se vuelve a la vista principal de reproducción.
 * No se muestra si no hay ninguna canción cargada.
 */
@Composable
fun MiniPlayer(
    state: PlaybackState,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    val now = state.nowPlaying ?: return
    val palette = LocalPalette.current
    // Recuadro de vidrio flotante, separado de los bordes de la pantalla.
    GlassPanel(
        Modifier
            .navigationBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentPadding = PaddingValues(0.dp),
    ) {
        LinearProgressIndicator(
            progress = { if (state.durationMs > 0) state.positionMs.toFloat() / state.durationMs else 0f },
            modifier = Modifier.fillMaxWidth(),
            color = palette.primary,
            trackColor = palette.rowOdd,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArt(now.artUri, size = 44.dp)
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
            ) {
                Text(
                    now.title, color = palette.text, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(now.artist, color = palette.textSecondary, fontSize = 12.sp, maxLines = 1)
            }
            IconButton(onClick = onPlayPause) {
                Icon(
                    if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    if (state.isPlaying) "Pausa" else "Reproducir", tint = palette.primary,
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Default.SkipNext, "Siguiente", tint = palette.text)
            }
        }
    }
}
