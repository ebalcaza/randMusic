package com.reproductor.musica.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.reproductor.musica.MusicApp
import com.reproductor.musica.di.AppContainer
import com.reproductor.musica.ui.screens.equalizer.EqualizerViewModel
import com.reproductor.musica.ui.screens.library.LibraryViewModel
import com.reproductor.musica.ui.screens.player.PlayerViewModel
import com.reproductor.musica.ui.screens.playlists.PlaylistsViewModel
import com.reproductor.musica.ui.screens.settings.SettingsViewModel
import com.reproductor.musica.ui.screens.video.VideoViewModel

/**
 * =====================================================================
 * AppViewModelProvider — fábrica de ViewModels (patrón FACTORY)
 * =====================================================================
 * Android crea los ViewModels (para que sobrevivan a rotaciones), pero
 * necesita saber CÓMO construirlos con sus dependencias. Aquí se le
 * indica, tomando las piezas del [AppContainer].
 *
 * Uso en una pantalla:
 *     val vm: PlayerViewModel = viewModel(factory = AppViewModelProvider.Factory)
 *
 * TIP: al crear un ViewModel nuevo, agregá un `initializer { ... }` aquí.
 */
object AppViewModelProvider {

    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = container()
            PlayerViewModel(
                player = c.musicPlayer,
                volume = c.volumeController,
                effects = c.audioEffects,
                settings = c.settingsRepository,
                playSongs = c.playSongs,
                toggleShuffle = c.toggleShuffle,
                cycleRepeat = c.cycleRepeat,
                togglePlayPause = c.togglePlayPause,
            )
        }
        initializer {
            val c = container()
            LibraryViewModel(c.observeLibrary, c.refreshLibrary, c.musicFolders)
        }
        initializer {
            PlaylistsViewModel(container().playlistUseCases)
        }
        initializer {
            val c = container()
            EqualizerViewModel(c.settingsRepository, c.audioEffects, c.selectEqualizerPreset, c.setEqualizerBand)
        }
        initializer {
            SettingsViewModel(container().settingsRepository)
        }
        initializer {
            val c = container()
            VideoViewModel(c.videoUseCases, c.videoPlayer)
        }
    }

    /** Obtiene el contenedor desde la Application. */
    private fun CreationExtras.container(): AppContainer =
        (this[APPLICATION_KEY] as MusicApp).container
}
