package com.reproductor.musica.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.domain.model.Song
import com.reproductor.musica.ui.theme.LocalPalette

/**
 * Fila de canción usada en TODAS las listas de canciones.
 * Muestra: # | nombre | banda creadora | minutos de duración.
 * El fondo alterna según [index] (par/impar).
 *
 * @param isCurrent resalta la canción que está sonando.
 * @param trailing  contenido extra a la derecha (menú, botón quitar...).
 *
 * TIP: para mostrar más datos (ej. el álbum), agregá otro Text en la Column.
 */
@Composable
fun SongRow(
    index: Int,
    song: Song,
    isCurrent: Boolean,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    val palette = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(alternatingRowColor(index))
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Columna "#": número, o un ícono de ecualizador si está sonando.
        if (isCurrent) {
            Icon(Icons.Default.GraphicEq, "Sonando", tint = palette.primary, modifier = Modifier.width(32.dp))
        } else {
            Text(
                "${index + 1}", color = palette.textSecondary, fontSize = 13.sp,
                textAlign = TextAlign.Center, modifier = Modifier.width(32.dp),
            )
        }
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                song.title,
                color = if (isCurrent) palette.primary else palette.text,
                fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                song.artist, color = palette.textSecondary, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Text(formatDuration(song.durationMs), color = palette.textSecondary, fontSize = 13.sp)
        trailing()
    }
}
