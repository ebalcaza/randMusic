package com.reproductor.musica.di

import android.content.Context
import com.reproductor.musica.data.DataModule
import com.reproductor.musica.domain.player.AudioEffectsController
import com.reproductor.musica.domain.player.MusicPlayer
import com.reproductor.musica.domain.player.VolumeController
import com.reproductor.musica.domain.repository.SettingsRepository
import com.reproductor.musica.domain.usecase.AddMusicFolderUseCase
import com.reproductor.musica.domain.usecase.AddSongsToPlaylistUseCase
import com.reproductor.musica.domain.usecase.MusicFolderUseCases
import com.reproductor.musica.domain.usecase.ObserveMusicFoldersUseCase
import com.reproductor.musica.domain.usecase.RemoveMusicFolderUseCase
import com.reproductor.musica.domain.usecase.CreatePlaylistUseCase
import com.reproductor.musica.domain.usecase.CycleRepeatModeUseCase
import com.reproductor.musica.domain.usecase.DeletePlaylistUseCase
import com.reproductor.musica.domain.usecase.ObserveLibraryUseCase
import com.reproductor.musica.domain.usecase.ObservePlaylistsUseCase
import com.reproductor.musica.domain.usecase.PlaySongsUseCase
import com.reproductor.musica.domain.usecase.PlaylistUseCases
import com.reproductor.musica.domain.usecase.RefreshLibraryUseCase
import com.reproductor.musica.domain.usecase.RemoveSongFromPlaylistUseCase
import com.reproductor.musica.domain.usecase.RenamePlaylistUseCase
import com.reproductor.musica.domain.usecase.SelectEqualizerPresetUseCase
import com.reproductor.musica.domain.usecase.SetEqualizerBandUseCase
import com.reproductor.musica.domain.usecase.SyncAudioEffectsUseCase
import com.reproductor.musica.domain.usecase.ToggleShuffleUseCase
import com.reproductor.musica.domain.usecase.TogglePlayPauseUseCase
import com.reproductor.musica.domain.player.VideoPlayer
import com.reproductor.musica.domain.usecase.CycleVideoSpeedUseCase
import com.reproductor.musica.domain.usecase.ObserveVideosUseCase
import com.reproductor.musica.domain.usecase.PlayVideosUseCase
import com.reproductor.musica.domain.usecase.RefreshVideosUseCase
import com.reproductor.musica.domain.usecase.ToggleVideoPlayPauseUseCase
import com.reproductor.musica.domain.usecase.VideoUseCases
import com.reproductor.musica.player.PlayerModule
import com.reproductor.musica.player.video.VideoSurfaceBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * =====================================================================
 * AppContainer — "raíz de composición" (Composition Root)
 * =====================================================================
 * Patrón INYECCIÓN DE DEPENDENCIAS manual / SERVICE LOCATOR:
 * es el ÚNICO lugar que conoce las clases concretas de :data y :player.
 * Todo lo que expone son INTERFACES del dominio y CASOS DE USO.
 *
 *   :data   (DataModule)   → MusicRepository, PlaylistRepository, SettingsRepository
 *   :player (PlayerModule) → MusicPlayer, AudioEffectsController, VolumeController,
 *                            VideoPlayer + VideoSurfaceBinder (fix3)
 *   :domain                → casos de uso que combinan lo anterior
 *
 * Los ViewModels se construyen en ui/AppViewModelProvider.kt pidiendo
 * piezas a este contenedor.
 *
 * TIP: si el proyecto crece mucho, este archivo se puede reemplazar por
 * Hilt/Koin sin tocar ViewModels ni dominio (solo cambia el "cableado").
 */
class AppContainer(context: Context) {

    /** Ámbito de corrutinas que vive mientras viva la app. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val data = DataModule(context)
    private val playerModule = PlayerModule.get(context)

    // ----------------- Contratos (interfaces del dominio) -----------------
    val settingsRepository: SettingsRepository get() = data.settingsRepository
    val musicPlayer: MusicPlayer get() = playerModule.musicPlayer
    val audioEffects: AudioEffectsController get() = playerModule.audioEffects
    val volumeController: VolumeController get() = playerModule.volumeController

    // ----------------- Casos de uso: biblioteca -----------------
    val observeLibrary by lazy { ObserveLibraryUseCase(data.musicRepository) }
    val refreshLibrary by lazy { RefreshLibraryUseCase(data.musicRepository) }
    /** Carpetas elegidas por el usuario (archivos DSD). */
    val musicFolders by lazy {
        MusicFolderUseCases(
            observe = ObserveMusicFoldersUseCase(settingsRepository),
            add = AddMusicFolderUseCase(settingsRepository, data.musicRepository),
            remove = RemoveMusicFolderUseCase(settingsRepository, data.musicRepository),
        )
    }

    // ----------------- Casos de uso: listas propias -----------------
    val playlistUseCases by lazy {
        val repo = data.playlistRepository
        PlaylistUseCases(
            observe = ObservePlaylistsUseCase(repo, data.musicRepository),
            create = CreatePlaylistUseCase(repo),
            rename = RenamePlaylistUseCase(repo),
            delete = DeletePlaylistUseCase(repo),
            addSongs = AddSongsToPlaylistUseCase(repo),
            removeSong = RemoveSongFromPlaylistUseCase(repo),
        )
    }

    // ----------------- Casos de uso: reproducción -----------------
    val playSongs by lazy { PlaySongsUseCase(musicPlayer) }
    val toggleShuffle by lazy { ToggleShuffleUseCase(musicPlayer) }
    val cycleRepeat by lazy { CycleRepeatModeUseCase(musicPlayer) }
    val togglePlayPause by lazy { TogglePlayPauseUseCase(musicPlayer) }

    // ----------------- Video (fix3) -----------------
    val videoPlayer: VideoPlayer get() = playerModule.videoPlayer
    /**
     * Superficie donde se dibuja el video. Es la ÚNICA pieza de :player que
     * llega a la interfaz (una SurfaceView es de Android por naturaleza).
     */
    val videoSurface: VideoSurfaceBinder get() = playerModule.videoSurface
    val videoUseCases by lazy {
        VideoUseCases(
            observe = ObserveVideosUseCase(data.videoRepository),
            refresh = RefreshVideosUseCase(data.videoRepository),
            play = PlayVideosUseCase(videoPlayer, musicPlayer),
            togglePlayPause = ToggleVideoPlayPauseUseCase(videoPlayer, musicPlayer),
            cycleSpeed = CycleVideoSpeedUseCase(videoPlayer),
        )
    }

    // ----------------- Casos de uso: ecualizador -----------------
    val selectEqualizerPreset by lazy { SelectEqualizerPresetUseCase(settingsRepository) }
    val setEqualizerBand by lazy { SetEqualizerBandUseCase(settingsRepository) }

    /** Arranca los procesos de fondo de la app. Lo llama MusicApp.onCreate. */
    fun start() {
        // Aplica siempre las preferencias guardadas al ecualizador real.
        SyncAudioEffectsUseCase(settingsRepository, audioEffects)(appScope)
    }
}
