package com.reproductor.musica.ui.screens.video

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.reproductor.musica.domain.model.Video
import com.reproductor.musica.domain.model.VideoFolder
import com.reproductor.musica.domain.model.VideoLibrary
import com.reproductor.musica.ui.components.alternatingRowColor
import com.reproductor.musica.ui.components.formatDuration
import com.reproductor.musica.ui.screens.library.GradientIcon
import com.reproductor.musica.ui.screens.library.GroupRow
import com.reproductor.musica.ui.screens.library.LibraryScaffold
import com.reproductor.musica.ui.theme.LocalPalette

/**
 * =====================================================================
 * Pantallas de BIBLIOTECA DE VIDEOS (fix3)
 * =====================================================================
 *  - [VideosScreen]: todos los videos (A-Z) o por carpetas.
 *  - [VideoFolderScreen]: los videos de una carpeta (más nuevos primero).
 * Usan el mismo LibraryScaffold que las listas de música (vidrio + mini
 * reproductor de música abajo). Tocar un video abre el reproductor.
 */

/**
 * @param onPlay (lista, índice) → reproduce y abre la pantalla de video.
 * @param onRefresh vuelve a escanear (también se llama al dar permiso).
 */
@Composable
fun VideosScreen(
    library: VideoLibrary,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onOpenFolder: (VideoFolder) -> Unit,
    onPlay: (List<Video>, Int) -> Unit,
    onBack: () -> Unit,
    miniPlayer: @Composable () -> Unit,
) {
    val palette = LocalPalette.current
    // Pestaña elegida; sobrevive a la rotación y a volver desde el reproductor.
    var byFolder by rememberSaveable { mutableStateOf(false) }

    // Permiso para leer videos (en Android 13+ es distinto del de audio).
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefresh() }

    LibraryScaffold(
        title = "Videos",
        subtitle = "${library.videos.size} videos · ${library.folders.size} carpetas",
        onBack = onBack,
        miniPlayer = miniPlayer,
        actions = {
            IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Volver a buscar", tint = palette.text) }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(false to "Todos", true to "Carpetas").forEach { (folders, label) ->
                    FilterChip(
                        selected = byFolder == folders,
                        onClick = { byFolder = folders },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primary,
                            selectedLabelColor = palette.onPrimary,
                            labelColor = palette.textSecondary,
                        ),
                    )
                }
            }
            when {
                isLoading && library.videos.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = palette.primary)
                }
                library.videos.isEmpty() -> NoVideos(
                    onGrant = { permissionLauncher.launch(videoPermission()) },
                )
                byFolder -> LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(library.folders, key = { _, f -> f.name }) { i, folder ->
                        GroupRow(
                            index = i,
                            title = folder.name,
                            subtitle = "${folder.videos.size} ${if (folder.videos.size == 1) "video" else "videos"}",
                            onClick = { onOpenFolder(folder) },
                            leading = { GradientIcon(Icons.Default.Folder) },
                        )
                    }
                }
                else -> VideoList(library.videos, onPlay)
            }
        }
    }
}

/** Videos de una carpeta. */
@Composable
fun VideoFolderScreen(
    folder: VideoFolder?,
    onPlay: (List<Video>, Int) -> Unit,
    onBack: () -> Unit,
    miniPlayer: @Composable () -> Unit,
) {
    val videos = folder?.videos.orEmpty()
    LibraryScaffold(
        title = folder?.name ?: "Carpeta",
        subtitle = "${videos.size} videos",
        onBack = onBack,
        miniPlayer = miniPlayer,
    ) {
        VideoList(videos, onPlay)
    }
}

/** Lista de videos con miniatura, duración, carpeta, calidad y peso. */
@Composable
private fun VideoList(videos: List<Video>, onPlay: (List<Video>, Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(videos, key = { _, v -> v.id }) { index, video ->
            VideoRow(index, video, onClick = { onPlay(videos, index) })
        }
    }
}

@Composable
private fun VideoRow(index: Int, video: Video, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(alternatingRowColor(index))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VideoThumbnail(video)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                video.title, color = palette.text, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOf(video.folder, video.qualityLabel, formatSize(video.sizeBytes))
                    .filter { it.isNotEmpty() }.joinToString(" · "),
                color = palette.textSecondary, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Miniatura 16:9 (un cuadro del video, lo saca Coil con VideoFrameDecoder)
 * con la duración en la esquina. Si no se puede sacar, ícono de película.
 */
@Composable
private fun VideoThumbnail(video: Video) {
    val palette = LocalPalette.current
    Box(
        Modifier
            .size(width = 120.dp, height = 68.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black),
    ) {
        SubcomposeAsyncImage(
            model = video.uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            error = {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Icon(Icons.Default.Movie, null, tint = palette.primary)
                }
            },
        )
        if (video.durationMs > 0) {
            Text(
                formatDuration(video.durationMs),
                color = Color.White, fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    }
}

/** Mensaje "no hay videos" + botón para dar el permiso por si falta. */
@Composable
private fun NoVideos(onGrant: () -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Default.Movie, null, tint = palette.textSecondary, modifier = Modifier.size(56.dp))
        Text(
            "No se encontraron videos.\nSi no le diste permiso a la app para ver tus videos, tocá el botón.",
            color = palette.textSecondary, textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        Button(
            onClick = onGrant,
            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
        ) { Text("Permitir ver videos") }
    }
}

/** Permiso de lectura de videos según la versión de Android. */
fun videoPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_VIDEO
    else Manifest.permission.READ_EXTERNAL_STORAGE

/** Bytes → "850 KB", "45 MB", "1,2 GB". */
fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> ""
    bytes < 1024L * 1024 -> "${bytes / 1024} KB"
    bytes < 1024L * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
    else -> "%.1f GB".format(bytes / (1024.0 * 1024 * 1024))
}
