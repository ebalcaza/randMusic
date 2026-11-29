package com.reproductor.musica.ui.navigation

import android.net.Uri

/**
 * =====================================================================
 * Rutas de navegación
 * =====================================================================
 * Cada pantalla tiene una "ruta" (como una dirección web). Centralizarlas
 * aquí evita errores de tipeo y deja ver de un vistazo todas las pantallas.
 *
 * TIP: para agregar una pantalla:
 *   1) agregá su ruta aquí,
 *   2) agregá un `composable(Routes.X) { ... }` en AppNavHost.kt,
 *   3) navegá con navController.navigate(Routes.X).
 */
object Routes {
    const val PLAYER = "player"            // vista principal
    const val SONGS = "songs"              // todas las canciones (A-Z)
    const val ALBUMS = "albums"
    const val ARTISTS = "artists"
    const val GENRES = "genres"
    const val PLAYLISTS = "playlists"
    const val EQUALIZER = "equalizer"
    const val THEMES = "themes"
    const val CUSTOM_THEME = "themes/custom"   // editor de 5 colores
    const val DONATE = "donate"                // colaborar con el equipo
    const val FOLDERS = "folders"              // carpetas de música (archivos DSD)
    const val VIDEOS = "videos"                // biblioteca de videos (fix3)
    const val VIDEO_FOLDER = "videos/folder/{name}"
    const val VIDEO_PLAYER = "videos/player"   // reproductor a pantalla completa

    const val ALBUM_DETAIL = "album/{albumId}"
    const val ARTIST_DETAIL = "artist/{name}"
    const val GENRE_DETAIL = "genre/{name}"
    const val PLAYLIST_DETAIL = "playlist/{playlistId}"
    const val PLAYLIST_ADD_SONGS = "playlist/{playlistId}/add"

    fun album(id: Long) = "album/$id"
    // Uri.encode: los nombres pueden tener "/", espacios, acentos...
    fun artist(name: String) = "artist/${Uri.encode(name)}"
    fun genre(name: String) = "genre/${Uri.encode(name)}"
    fun playlist(id: Long) = "playlist/$id"
    fun playlistAddSongs(id: Long) = "playlist/$id/add"
    fun videoFolder(name: String) = "videos/folder/${Uri.encode(name)}"
}
