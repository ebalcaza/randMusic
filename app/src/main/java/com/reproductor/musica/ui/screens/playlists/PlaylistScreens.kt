package com.reproductor.musica.ui.screens.playlists

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.domain.model.PlaylistWithSongs
import com.reproductor.musica.domain.model.Song
import com.reproductor.musica.ui.components.ConfirmDialog
import com.reproductor.musica.ui.components.EmptyState
import com.reproductor.musica.ui.components.TextInputDialog
import com.reproductor.musica.ui.components.alternatingRowColor
import com.reproductor.musica.ui.components.formatDuration
import com.reproductor.musica.ui.screens.library.GradientIcon
import com.reproductor.musica.ui.screens.library.GroupRow
import com.reproductor.musica.ui.screens.library.LibraryScaffold
import com.reproductor.musica.ui.screens.library.LibraryScreenCommon
import com.reproductor.musica.ui.screens.library.SongList
import com.reproductor.musica.ui.theme.LocalPalette

/**
 * =====================================================================
 * Pantallas de LISTAS DEL USUARIO
 * =====================================================================
 *  - PlaylistsScreen       todas las listas + botón "Nueva lista"
 *  - PlaylistDetailScreen  canciones de una lista: reproducir, renombrar,
 *                          borrar, agregar y quitar canciones
 *  - AddSongsScreen        selector (con buscador) para agregar canciones
 */

/**
 * Pantalla "Mis listas": una fila por lista (nombre, cantidad de canciones y
 * duración total). Si no hay ninguna, muestra un botón grande para crear la primera.
 *
 * @param onCreate recibe el nombre de la lista nueva.
 * @param onOpen   abre el detalle de la lista tocada.
 * @param common   lo que comparten todas las pantallas de biblioteca (volver, mini reproductor…).
 */
@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistWithSongs>,
    onCreate: (String) -> Unit,
    onOpen: (PlaylistWithSongs) -> Unit,
    common: LibraryScreenCommon,
) {
    val palette = LocalPalette.current
    // true = está abierto el diálogo "Nueva lista".
    var showCreate by remember { mutableStateOf(false) }

    LibraryScaffold(
        title = "Mis listas",
        subtitle = "${playlists.size} listas",
        onBack = common.onBack,
        miniPlayer = common.miniPlayer,
        actions = {
            IconButton(onClick = { showCreate = true }) { Icon(Icons.Default.Add, "Nueva lista", tint = palette.primary) }
        },
    ) {
        if (playlists.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyState("Todavía no creaste listas.", Modifier.weight(1f))
                Button(
                    onClick = { showCreate = true },
                    modifier = Modifier.padding(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                ) { Text("Crear mi primera lista") }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(playlists, key = { _, p -> p.id }) { i, p ->
                    GroupRow(
                        index = i,
                        title = p.name,
                        subtitle = "${p.songs.size} canciones · ${formatDuration(p.songs.sumOf { it.durationMs })}",
                        onClick = { onOpen(p) },
                        leading = { GradientIcon(Icons.AutoMirrored.Filled.QueueMusic) },
                    )
                }
            }
        }
    }

    // Diálogos: se dibujan "encima" de la pantalla cuando su variable es true.
    if (showCreate) {
        TextInputDialog(
            title = "Nueva lista", confirmText = "Crear",
            onDismiss = { showCreate = false },
            onConfirm = { onCreate(it); showCreate = false },
        )
    }
}

/**
 * Detalle de una lista: sus canciones (en el orden en que se agregaron) con
 * botones Reproducir / Aleatorio, y arriba: agregar canciones, renombrar y borrar.
 * Cada fila tiene un botón para QUITAR la canción de la lista (no del teléfono).
 *
 * @param playlist null si la lista se borró mientras se miraba (muestra un aviso).
 */
@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistWithSongs?,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onAddSongs: () -> Unit,
    onRemoveSong: (Song) -> Unit,
    common: LibraryScreenCommon,
) {
    val palette = LocalPalette.current
    // Qué diálogo está abierto (renombrar o confirmar borrado).
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    LibraryScaffold(
        title = playlist?.name ?: "Lista",
        subtitle = playlist?.let { "${it.songs.size} canciones" },
        onBack = common.onBack,
        miniPlayer = common.miniPlayer,
        actions = {
            if (playlist != null) {
                IconButton(onClick = onAddSongs) { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, "Agregar canciones", tint = palette.primary) }
                IconButton(onClick = { showRename = true }) { Icon(Icons.Default.Edit, "Renombrar", tint = palette.text) }
                IconButton(onClick = { showDelete = true }) { Icon(Icons.Default.Delete, "Borrar lista", tint = palette.text) }
            }
        },
    ) {
        if (playlist == null) {
            EmptyState("La lista ya no existe"); return@LibraryScaffold
        }
        SongList(
            songs = playlist.songs,
            currentSongId = common.currentSongId,
            onPlay = { i, s -> common.play(playlist.songs, i, s) },
            playlistActions = null,
            emptyMessage = "Lista vacía. Tocá el ícono + de arriba para agregar canciones.",
            // En una lista propia, cada fila tiene un botón para QUITAR la canción.
            rowTrailing = { song ->
                IconButton(onClick = { onRemoveSong(song) }) {
                    Icon(Icons.Default.RemoveCircleOutline, "Quitar de la lista", tint = palette.complementary)
                }
            },
        )
    }

    if (showRename && playlist != null) {
        TextInputDialog(
            title = "Renombrar lista", initial = playlist.name,
            onDismiss = { showRename = false },
            onConfirm = { onRename(it); showRename = false },
        )
    }
    if (showDelete && playlist != null) {
        ConfirmDialog(
            title = "Borrar lista",
            message = "¿Borrar \"${playlist.name}\"? Las canciones NO se borran del teléfono.",
            onDismiss = { showDelete = false },
            onConfirm = { showDelete = false; onDelete() },
        )
    }
}

/**
 * Selector de canciones para agregar a una lista.
 * Las que ya están en la lista aparecen marcadas y deshabilitadas.
 */
@Composable
fun AddSongsScreen(
    playlist: PlaylistWithSongs?,
    allSongs: List<Song>,
    onConfirm: (List<Long>) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalPalette.current
    // IDs que YA están en la lista (se muestran tildados y no se pueden tocar).
    val already = remember(playlist) { playlist?.songs?.map { it.id }?.toSet().orEmpty() }
    // IDs que el usuario va tildando ahora.
    val selected = remember { mutableListOf<Long>().toMutableStateList() }
    // Texto del buscador (rememberSaveable: no se borra al girar la pantalla).
    var query by rememberSaveable { mutableStateOf("") }
    // Canciones que coinciden con la búsqueda (título, artista o disco; ignora mayúsculas).
    val filtered = remember(query, allSongs) {
        if (query.isBlank()) allSongs
        else allSongs.filter {
            it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true) ||
                    it.album.contains(query, ignoreCase = true)
        }
    }

    LibraryScaffold(
        title = "Agregar a ${playlist?.name ?: "lista"}",
        subtitle = "${selected.size} seleccionadas",
        onBack = onBack,
        // En esta pantalla, en lugar del mini reproductor va el botón "Agregar N canciones".
        miniPlayer = {
            Button(
                onClick = { onConfirm(selected.toList()) },
                enabled = selected.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
            ) { Text("Agregar ${selected.size} canciones") }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                placeholder = { Text("Buscar canción, artista o disco") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(filtered, key = { _, s -> s.id }) { i, song ->
                    val inList = song.id in already
                    val checked = inList || song.id in selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(alternatingRowColor(i))
                            .clickable(enabled = !inList) {
                                if (song.id in selected) selected.remove(song.id) else selected.add(song.id)
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked, enabled = !inList, onCheckedChange = null,
                            colors = CheckboxDefaults.colors(checkedColor = palette.primary),
                        )
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(
                                song.title, color = palette.text, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (inList) "${song.artist} · ya está en la lista" else song.artist,
                                color = palette.textSecondary, fontSize = 13.sp, maxLines = 1,
                            )
                        }
                        Text(formatDuration(song.durationMs), color = palette.textSecondary, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
