package com.reproductor.musica.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.reproductor.musica.domain.model.PlaylistWithSongs
import com.reproductor.musica.domain.model.Song
import com.reproductor.musica.ui.components.AddToPlaylistDialog
import com.reproductor.musica.ui.components.AppTopBar
import com.reproductor.musica.ui.components.EmptyState
import com.reproductor.musica.ui.components.GlassPanel
import com.reproductor.musica.ui.components.GradientScreen
import com.reproductor.musica.ui.components.SongRow
import com.reproductor.musica.ui.components.alternatingRowColor
import com.reproductor.musica.ui.theme.LocalPalette

/**
 * =====================================================================
 * Piezas compartidas por las pantallas de listas de canciones
 * =====================================================================
 */

/**
 * Estructura común de las pantallas de biblioteca:
 * barra superior + contenido + mini reproductor abajo.
 */
@Composable
fun LibraryScaffold(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    miniPlayer: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    // Cada pantalla de lista tiene su propio mosaico (según el título).
    GradientScreen(mosaicSeed = title.hashCode()) {
        AppTopBar(title = title, subtitle = subtitle, onBack = onBack, actions = actions)
        // La lista va dentro de un recuadro de vidrio.
        GlassPanel(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentPadding = PaddingValues(0.dp),
        ) {
            Box(Modifier.fillMaxSize()) { content() }
        }
        miniPlayer()
    }
}

/**
 * Lo que una lista de canciones puede hacer con las listas del usuario.
 * Se pasa como un solo objeto para no repetir 3 parámetros en cada pantalla.
 */
class PlaylistActions(
    val playlists: List<PlaylistWithSongs>,
    val addToPlaylist: (playlistId: Long, songId: Long) -> Unit,
    val createWithSong: (name: String, songId: Long) -> Unit,
)

/**
 * Lista de canciones con:
 *  - encabezado opcional ([header]),
 *  - botones "Reproducir" y "Aleatorio",
 *  - filas con #, nombre, banda y duración (fondo alternado),
 *  - menú por canción: "Agregar a lista" (o [rowTrailing] personalizado).
 *
 * @param onPlay (índice tocado o null, aleatorio o null) → PlayerViewModel.play.
 */
@Composable
fun SongList(
    songs: List<Song>,
    currentSongId: Long?,
    onPlay: (startIndex: Int?, shuffle: Boolean?) -> Unit,
    playlistActions: PlaylistActions?,
    emptyMessage: String = "No se encontraron canciones",
    header: (@Composable () -> Unit)? = null,
    rowTrailing: (@Composable (Song) -> Unit)? = null,
) {
    var songForDialog by remember { mutableStateOf<Song?>(null) }

    if (songs.isEmpty() && header == null) {
        EmptyState(emptyMessage)
        return
    }

    LazyColumn(Modifier.fillMaxSize()) {
        if (header != null) item { header() }
        item { PlayButtonsRow(enabled = songs.isNotEmpty(), onPlay = onPlay) }
        if (songs.isEmpty()) item { EmptyState(emptyMessage) }
        itemsIndexed(songs, key = { i, s -> "${s.id}-$i" }) { index, song ->
            SongRow(
                index = index,
                song = song,
                isCurrent = song.id == currentSongId,
                onClick = { onPlay(index, null) },
                trailing = {
                    when {
                        rowTrailing != null -> rowTrailing(song)
                        playlistActions != null -> SongMenu(onAddToPlaylist = { songForDialog = song })
                    }
                },
            )
        }
    }

    // Diálogo "Agregar a lista"
    val target = songForDialog
    if (target != null && playlistActions != null) {
        AddToPlaylistDialog(
            playlists = playlistActions.playlists,
            onDismiss = { songForDialog = null },
            onPick = { id -> playlistActions.addToPlaylist(id, target.id); songForDialog = null },
            onCreateNew = { name -> playlistActions.createWithSong(name, target.id); songForDialog = null },
        )
    }
}

/** Botones "Reproducir todo" y "Aleatorio" de una lista. */
@Composable
private fun PlayButtonsRow(enabled: Boolean, onPlay: (Int?, Boolean?) -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = { onPlay(null, false) }, enabled = enabled, modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
        ) {
            Icon(Icons.Default.PlayArrow, null)
            Text("Reproducir", Modifier.padding(start = 6.dp))
        }
        OutlinedButton(
            onClick = { onPlay(null, true) }, enabled = enabled, modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.complementary),
        ) {
            Icon(Icons.Default.Shuffle, null)
            Text("Aleatorio", Modifier.padding(start = 6.dp))
        }
    }
}

/** Menú de tres puntos de cada canción. TIP: agregá aquí más opciones. */
@Composable
private fun SongMenu(onAddToPlaylist: () -> Unit) {
    val palette = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Default.MoreVert, "Opciones", tint = palette.textSecondary)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Agregar a lista") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null) },
                onClick = { open = false; onAddToPlaylist() },
            )
        }
    }
}

/** Fila genérica (álbum, artista, género, lista) con fondo alternado. */
@Composable
fun GroupRow(
    index: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(alternatingRowColor(index))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(
                title, color = palette.text, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle, color = palette.textSecondary, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}

/** Ícono cuadrado con degradé (principal → complementario) para artistas, géneros y listas. */
@Composable
fun GradientIcon(icon: ImageVector) {
    val palette = LocalPalette.current
    Box(
        Modifier
            .size(52.dp)
            .background(Brush.linearGradient(listOf(palette.primary, palette.complementary)), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = palette.onPrimary)
    }
}
