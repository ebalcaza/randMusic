package com.reproductor.musica.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.reproductor.musica.MusicApp
import com.reproductor.musica.domain.model.Video
import com.reproductor.musica.ui.screens.video.VideoFolderScreen
import com.reproductor.musica.ui.screens.video.VideoPlayerScreen
import com.reproductor.musica.ui.screens.video.VideoViewModel
import com.reproductor.musica.ui.screens.video.VideosScreen
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.reproductor.musica.domain.audio.dsd.DsdContainer
import com.reproductor.musica.ui.AppViewModelProvider
import com.reproductor.musica.ui.components.MiniPlayer
import com.reproductor.musica.ui.screens.equalizer.EqualizerScreen
import com.reproductor.musica.ui.screens.equalizer.EqualizerViewModel
import com.reproductor.musica.ui.screens.folders.MusicFoldersScreen
import com.reproductor.musica.ui.screens.library.AlbumDetailScreen
import com.reproductor.musica.ui.screens.library.AlbumsScreen
import com.reproductor.musica.ui.screens.library.ArtistsScreen
import com.reproductor.musica.ui.screens.library.GenresScreen
import com.reproductor.musica.ui.screens.library.LibraryScreenCommon
import com.reproductor.musica.ui.screens.library.LibraryViewModel
import com.reproductor.musica.ui.screens.library.PlaylistActions
import com.reproductor.musica.ui.screens.library.SongCollectionScreen
import com.reproductor.musica.ui.screens.library.SongsScreen
import com.reproductor.musica.ui.screens.player.PlayerNavigation
import com.reproductor.musica.ui.screens.player.PlayerScreen
import com.reproductor.musica.ui.screens.player.PlayerViewModel
import com.reproductor.musica.ui.screens.playlists.AddSongsScreen
import com.reproductor.musica.ui.screens.playlists.PlaylistDetailScreen
import com.reproductor.musica.ui.screens.playlists.PlaylistsScreen
import com.reproductor.musica.ui.screens.playlists.PlaylistsViewModel
import com.reproductor.musica.ui.screens.settings.SettingsViewModel
import com.reproductor.musica.ui.screens.donate.DonateScreen
import com.reproductor.musica.ui.screens.settings.CustomThemeScreen
import com.reproductor.musica.ui.screens.settings.ThemesScreen
import com.reproductor.musica.ui.theme.AppPalettes

/**
 * =====================================================================
 * AppNavHost — mapa de pantallas de la app
 * =====================================================================
 * Conecta cada ruta (Routes.kt) con su pantalla y le pasa los datos de
 * los ViewModels. Patrón MEDIADOR: las pantallas no se conocen entre sí;
 * solo avisan "quiero ir a X" y este archivo decide cómo.
 *
 * Los ViewModels compartidos (reproductor, biblioteca, listas) se crean
 * aquí UNA vez y se pasan a las pantallas que los necesitan.
 */
@Composable
fun AppNavHost(
    settingsVm: SettingsViewModel,
    canVisualize: Boolean,
    onRequestVisualizerPermission: () -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val playerVm: PlayerViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val libraryVm: LibraryViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val playlistsVm: PlaylistsViewModel = viewModel(factory = AppViewModelProvider.Factory)

    // collectAsStateWithLifecycle: convierte cada StateFlow en un valor que, al
    // cambiar, redibuja las pantallas. Se pausa sola si la app pasa a segundo plano.
    val playerState by playerVm.uiState.collectAsStateWithLifecycle()
    val library by libraryVm.library.collectAsStateWithLifecycle()
    val isLoading by libraryVm.isLoading.collectAsStateWithLifecycle()
    val playlists by playlistsVm.playlists.collectAsStateWithLifecycle()
    val visualizerFrames = remember(playerVm) { playerVm.visualizerFrames() }

    // Volver a la vista principal sin apilar pantallas repetidas.
    val goToPlayer: () -> Unit = { navController.popBackStack(Routes.PLAYER, inclusive = false) }
    val back: () -> Unit = { navController.popBackStack() }

    // Piezas comunes a las pantallas de biblioteca.
    val common = LibraryScreenCommon(
        currentSongId = playerState.playback.nowPlaying?.songId,
        onBack = back,
        miniPlayer = {
            MiniPlayer(
                state = playerState.playback,
                onOpen = goToPlayer,
                onPlayPause = playerVm::onPlayPause,
                onNext = playerVm::onNext,
            )
        },
        play = { songs, index, shuffle -> playerVm.play(songs, index, shuffle) },
        playlistActions = PlaylistActions(
            playlists = playlists,
            addToPlaylist = { listId, songId -> playlistsVm.addSongs(listId, listOf(songId)) },
            createWithSong = { name, songId -> playlistsVm.create(name, listOf(songId)) },
        ),
    )

    // Videos (fix3): reproducir = cargar la cola (pausa la música) + abrir el reproductor.
    val videoVm: VideoViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val context = LocalContext.current
    val videoSurface = remember { (context.applicationContext as MusicApp).container.videoSurface }
    val playVideo: (List<Video>, Int) -> Unit = { list, index ->
        videoVm.play(list, index)
        navController.navigate(Routes.VIDEO_PLAYER) { launchSingleTop = true }
    }

    NavHost(navController = navController, startDestination = Routes.PLAYER) {

        composable(Routes.PLAYER) {
            PlayerScreen(
                vm = playerVm,
                state = playerState,
                frames = visualizerFrames,
                canVisualize = canVisualize,
                onRequestVisualizerPermission = onRequestVisualizerPermission,
                nav = PlayerNavigation(
                    toSongs = { navController.navigate(Routes.SONGS) },
                    toAlbums = { navController.navigate(Routes.ALBUMS) },
                    toArtists = { navController.navigate(Routes.ARTISTS) },
                    toGenres = { navController.navigate(Routes.GENRES) },
                    toPlaylists = { navController.navigate(Routes.PLAYLISTS) },
                    toEqualizer = { navController.navigate(Routes.EQUALIZER) },
                    toThemes = { navController.navigate(Routes.THEMES) },
                    toDonate = { navController.navigate(Routes.DONATE) },
                    toVideos = { navController.navigate(Routes.VIDEOS) },
                ),
            )
        }

        // ------------------------- Biblioteca -------------------------
        composable(Routes.SONGS) {
            SongsScreen(
                songs = library.songs,
                isLoading = isLoading,
                onRefresh = libraryVm::refresh,
                onFolders = { navController.navigate(Routes.FOLDERS) },
                common = common,
            )
        }
        // Carpetas donde buscar archivos DSD (Android no los encuentra solo).
        composable(Routes.FOLDERS) {
            val folders by libraryVm.musicFolders.collectAsStateWithLifecycle()
            MusicFoldersScreen(
                folders = folders,
                dsdCount = library.songs.count { s -> DsdContainer.entries.any { it.mimeType == s.mimeType } },
                isLoading = isLoading,
                onAdd = libraryVm::addFolder,
                onRemove = libraryVm::removeFolder,
                onBack = back,
            )
        }
        composable(Routes.ALBUMS) {
            AlbumsScreen(library.albums, { navController.navigate(Routes.album(it.id)) }, common)
        }
        composable(Routes.ARTISTS) {
            ArtistsScreen(library.artists, { navController.navigate(Routes.artist(it.name)) }, common)
        }
        composable(Routes.GENRES) {
            GenresScreen(library.genres, { navController.navigate(Routes.genre(it.name)) }, common)
        }
        composable(
            Routes.ALBUM_DETAIL,
            arguments = listOf(navArgument("albumId") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("albumId")
            AlbumDetailScreen(library.albums.firstOrNull { it.id == id }, common)
        }
        composable(Routes.ARTIST_DETAIL) { entry ->
            val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
            SongCollectionScreen(name, library.artists.firstOrNull { it.name == name }?.songs.orEmpty(), common)
        }
        composable(Routes.GENRE_DETAIL) { entry ->
            val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
            SongCollectionScreen(name, library.genres.firstOrNull { it.name == name }?.songs.orEmpty(), common)
        }

        // ------------------------- Listas propias -------------------------
        composable(Routes.PLAYLISTS) {
            PlaylistsScreen(
                playlists = playlists,
                onCreate = { playlistsVm.create(it) },
                onOpen = { navController.navigate(Routes.playlist(it.id)) },
                common = common,
            )
        }
        composable(
            Routes.PLAYLIST_DETAIL,
            arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("playlistId") ?: -1
            PlaylistDetailScreen(
                playlist = playlists.firstOrNull { it.id == id },
                onRename = { playlistsVm.rename(id, it) },
                onDelete = { playlistsVm.delete(id); back() },
                onAddSongs = { navController.navigate(Routes.playlistAddSongs(id)) },
                onRemoveSong = { playlistsVm.removeSong(id, it.id) },
                common = common,
            )
        }
        composable(
            Routes.PLAYLIST_ADD_SONGS,
            arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("playlistId") ?: -1
            AddSongsScreen(
                playlist = playlists.firstOrNull { it.id == id },
                allSongs = library.songs,
                onConfirm = { ids -> playlistsVm.addSongs(id, ids); back() },
                onBack = back,
            )
        }

        // ------------------------- Ajustes -------------------------
        composable(Routes.EQUALIZER) {
            val eqVm: EqualizerViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val eqState by eqVm.uiState.collectAsStateWithLifecycle()
            EqualizerScreen(eqState, eqVm, onBack = back)
        }
        composable(Routes.THEMES) {
            val themeKey by settingsVm.themeKey.collectAsStateWithLifecycle()
            val customColors by settingsVm.customColors.collectAsStateWithLifecycle()
            ThemesScreen(
                selectedKey = themeKey,
                customPalette = AppPalettes.custom(customColors),
                onSelect = settingsVm::onThemeSelected,
                onEditCustom = { navController.navigate(Routes.CUSTOM_THEME) },
                onBack = back,
            )
        }
        // ------------------------- Videos (fix3) -------------------------
        composable(Routes.VIDEOS) {
            val videos by videoVm.library.collectAsStateWithLifecycle()
            val loadingVideos by videoVm.isLoading.collectAsStateWithLifecycle()
            // Se vuelve a leer cada vez que se entra (es rápido y toma videos nuevos).
            LaunchedEffect(Unit) { videoVm.refresh() }
            VideosScreen(
                library = videos,
                isLoading = loadingVideos,
                onRefresh = videoVm::refresh,
                onOpenFolder = { navController.navigate(Routes.videoFolder(it.name)) },
                onPlay = playVideo,
                onBack = back,
                miniPlayer = common.miniPlayer,
            )
        }
        composable(Routes.VIDEO_FOLDER) { entry ->
            val videos by videoVm.library.collectAsStateWithLifecycle()
            val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
            VideoFolderScreen(
                folder = videos.folders.firstOrNull { it.name == name },
                onPlay = playVideo,
                onBack = back,
                miniPlayer = common.miniPlayer,
            )
        }
        composable(Routes.VIDEO_PLAYER) {
            val videoState by videoVm.playback.collectAsStateWithLifecycle()
            VideoPlayerScreen(
                state = videoState,
                surface = videoSurface,
                vm = videoVm,
                onBack = back,
            )
        }

        // ------------------------- Colaborar -------------------------
        composable(Routes.DONATE) { DonateScreen(onBack = back) }
        composable(Routes.CUSTOM_THEME) {
            val customColors by settingsVm.customColors.collectAsStateWithLifecycle()
            val randomOnStart by settingsVm.randomColorsOnStart.collectAsStateWithLifecycle()
            CustomThemeScreen(
                initialColors = customColors,
                randomOnStart = randomOnStart,
                onRandomOnStartChange = settingsVm::onRandomColorsOnStartChange,
                onApply = settingsVm::onCustomThemeSaved,
                onBack = back,
            )
        }
    }
}
