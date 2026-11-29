package com.reproductor.musica.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.domain.model.Album
import com.reproductor.musica.domain.model.Artist
import com.reproductor.musica.domain.model.Genre
import com.reproductor.musica.domain.model.Song
import com.reproductor.musica.ui.components.AlbumArt
import com.reproductor.musica.ui.components.EmptyState
import com.reproductor.musica.ui.components.formatDuration
import com.reproductor.musica.ui.theme.LocalPalette

/**
 * =====================================================================
 * Pantallas de la BIBLIOTECA
 * =====================================================================
 *  - SongsScreen        todas las canciones, orden alfabético
 *  - AlbumsScreen       discos (portada o CD, nombre, banda, año si existe)
 *  - ArtistsScreen      artistas
 *  - GenresScreen       géneros
 *  - AlbumDetailScreen  canciones de un disco
 *  - SongCollectionScreen canciones de un artista o género
 *
 * Todas reciben datos ya listos y "callbacks" (funciones) para avisar
 * acciones. No conocen ViewModels → fáciles de reutilizar y probar.
 */

/** Datos/acciones comunes a todas las pantallas de biblioteca. */
class LibraryScreenCommon(
    val currentSongId: Long?,
    val onBack: () -> Unit,
    val miniPlayer: @Composable () -> Unit,
    val play: (songs: List<Song>, startIndex: Int?, shuffle: Boolean?) -> Unit,
    val playlistActions: PlaylistActions,
)

/** Todas las canciones ordenadas alfabéticamente. */
@Composable
fun SongsScreen(
    songs: List<Song>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onFolders: () -> Unit,
    common: LibraryScreenCommon,
) {
    LibraryScaffold(
        title = "Canciones",
        subtitle = "${songs.size} canciones · A-Z",
        onBack = common.onBack,
        miniPlayer = common.miniPlayer,
        actions = {
            // Carpetas de música: para encontrar archivos DSD (.dsf / .dff).
            IconButton(onClick = onFolders) {
                Icon(Icons.Default.CreateNewFolder, "Carpetas de música (DSD)", tint = LocalPalette.current.text)
            }
            RefreshAction(isLoading, onRefresh)
        },
    ) {
        SongList(
            songs = songs,
            currentSongId = common.currentSongId,
            onPlay = { i, s -> common.play(songs, i, s) },
            playlistActions = common.playlistActions,
            emptyMessage = "No se encontró música en el teléfono.\nCopiá archivos mp3, wav, flac… a la memoria y tocá ⟳.\n¿Tenés DSD (.dsf/.dff)? Agregá su carpeta con el ícono de carpeta.",
        )
    }
}

/** Lista de discos. */
@Composable
fun AlbumsScreen(albums: List<Album>, onAlbumClick: (Album) -> Unit, common: LibraryScreenCommon) {
    LibraryScaffold("Álbumes", "${albums.size} discos", common.onBack, common.miniPlayer) {
        if (albums.isEmpty()) EmptyState("No hay álbumes") else
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(albums, key = { _, a -> a.id }) { i, album ->
                    GroupRow(
                        index = i,
                        title = album.name,
                        subtitle = albumSubtitle(album),
                        onClick = { onAlbumClick(album) },
                        leading = { AlbumArt(album.artUri, size = 56.dp) },
                    )
                }
            }
    }
}

/** "Banda · 1999 · 12 canciones" — el año solo si se conoce. */
private fun albumSubtitle(album: Album) = buildList {
    add(album.artist)
    if (album.year > 0) add(album.year.toString())
    add("${album.songs.size} canciones")
}.joinToString(" · ")

/** Lista de artistas. */
@Composable
fun ArtistsScreen(artists: List<Artist>, onArtistClick: (Artist) -> Unit, common: LibraryScreenCommon) {
    LibraryScaffold("Artistas", "${artists.size} artistas", common.onBack, common.miniPlayer) {
        if (artists.isEmpty()) EmptyState("No hay artistas") else
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(artists, key = { _, a -> a.name }) { i, artist ->
                    GroupRow(
                        index = i,
                        title = artist.name,
                        subtitle = "${artist.albumCount} discos · ${artist.songs.size} canciones",
                        onClick = { onArtistClick(artist) },
                        leading = { GradientIcon(Icons.Default.Person) },
                    )
                }
            }
    }
}

/** Lista de géneros. */
@Composable
fun GenresScreen(genres: List<Genre>, onGenreClick: (Genre) -> Unit, common: LibraryScreenCommon) {
    LibraryScaffold("Géneros", "${genres.size} géneros", common.onBack, common.miniPlayer) {
        if (genres.isEmpty()) EmptyState("No hay géneros") else
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(genres, key = { _, g -> g.name }) { i, genre ->
                    GroupRow(
                        index = i,
                        title = genre.name,
                        subtitle = "${genre.songs.size} canciones",
                        onClick = { onGenreClick(genre) },
                        leading = { GradientIcon(Icons.Default.Category) },
                    )
                }
            }
    }
}

/** Canciones de un disco con encabezado de portada grande. */
@Composable
fun AlbumDetailScreen(album: Album?, common: LibraryScreenCommon) {
    val palette = LocalPalette.current
    LibraryScaffold(album?.name ?: "Álbum", album?.artist, common.onBack, common.miniPlayer) {
        if (album == null) {
            EmptyState("Álbum no encontrado"); return@LibraryScaffold
        }
        SongList(
            songs = album.songs,
            currentSongId = common.currentSongId,
            onPlay = { i, s -> common.play(album.songs, i, s) },
            playlistActions = common.playlistActions,
            header = {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(palette.surface, palette.background.copy(alpha = 0f))))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArt(album.artUri, size = 120.dp, cornerRadius = 14.dp)
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(album.name, color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(album.artist, color = palette.complementary, fontSize = 15.sp)
                        // El año solo se muestra si está disponible.
                        if (album.year > 0) Text(album.year.toString(), color = palette.textSecondary)
                        Text(
                            "${album.songs.size} canciones · ${formatDuration(album.songs.sumOf { it.durationMs })}",
                            color = palette.textSecondary, fontSize = 13.sp,
                        )
                    }
                }
            },
        )
    }
}

/** Canciones de un artista o de un género. */
@Composable
fun SongCollectionScreen(title: String, songs: List<Song>, common: LibraryScreenCommon) {
    LibraryScaffold(title, "${songs.size} canciones", common.onBack, common.miniPlayer) {
        SongList(
            songs = songs,
            currentSongId = common.currentSongId,
            onPlay = { i, s -> common.play(songs, i, s) },
            playlistActions = common.playlistActions,
        )
    }
}

/** Botón "volver a escanear" con indicador de carga. */
@Composable
private fun RefreshAction(isLoading: Boolean, onRefresh: () -> Unit) {
    val palette = LocalPalette.current
    if (isLoading) {
        CircularProgressIndicator(color = palette.primary, modifier = Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
    } else {
        IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Volver a buscar música", tint = palette.text) }
    }
}
