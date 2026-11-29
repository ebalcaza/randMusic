package com.reproductor.musica.ui.screens.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reproductor.musica.domain.model.PlaybackState
import com.reproductor.musica.domain.model.Song
import com.reproductor.musica.domain.model.VisualizerFrame
import com.reproductor.musica.domain.model.VisualizerMode
import com.reproductor.musica.domain.model.VolumeState
import com.reproductor.musica.domain.player.AudioEffectsController
import com.reproductor.musica.domain.player.MusicPlayer
import com.reproductor.musica.domain.player.VolumeController
import com.reproductor.musica.domain.repository.SettingsRepository
import com.reproductor.musica.domain.usecase.CycleRepeatModeUseCase
import com.reproductor.musica.domain.usecase.PlaySongsUseCase
import com.reproductor.musica.domain.usecase.ToggleShuffleUseCase
import com.reproductor.musica.domain.usecase.TogglePlayPauseUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Todo lo que la vista de reproducción necesita dibujar (patrón UI STATE:
 * un solo objeto inmutable que describe la pantalla completa).
 */
data class PlayerUiState(
    val playback: PlaybackState = PlaybackState(),
    val volume: VolumeState = VolumeState(),
    val visualizerMode: VisualizerMode = VisualizerMode.WAVE,
)

/**
 * =====================================================================
 * PlayerViewModel — lógica de la vista principal (reproducción)
 * =====================================================================
 * Patrón MVVM con flujo unidireccional (UDF):
 *   Pantalla --(acciones: onPlayPause, onNext...)--> ViewModel
 *   ViewModel --(estado: uiState)--> Pantalla
 * La pantalla nunca modifica el estado directamente.
 *
 * Es compartido por varias pantallas (mini reproductor de las listas),
 * por eso se crea a nivel de la navegación (AppNavHost).
 */
class PlayerViewModel(
    private val player: MusicPlayer,
    private val volume: VolumeController,
    private val effects: AudioEffectsController,
    private val settings: SettingsRepository,
    private val playSongs: PlaySongsUseCase,
    private val toggleShuffle: ToggleShuffleUseCase,
    private val cycleRepeat: CycleRepeatModeUseCase,
    private val togglePlayPause: TogglePlayPauseUseCase,
) : ViewModel() {

    companion object {
        /** Salto de los botones adelantar/retroceder. TIP: cambialo aquí. */
        const val SEEK_STEP_MS = 10_000L
    }

    val uiState: StateFlow<PlayerUiState> = combine(
        player.state,
        volume.volume,
        settings.settings.map { it.visualizerMode },
    ) { playback, vol, mode -> PlayerUiState(playback, vol, mode) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerUiState())

    /**
     * Cuadros del visualizador. La pantalla los recolecta solo mientras
     * está visible → el Visualizer de Android se apaga al salir (batería).
     */
    fun visualizerFrames(): Flow<VisualizerFrame> = effects.visualizerFrames()

    // ----------------------- Acciones de la pantalla -----------------------
    fun onPlayPause() = togglePlayPause()
    fun onStop() = player.stop()
    fun onNext() = player.next()
    fun onPrevious() = player.previous()
    fun onRewind() = player.seekBy(-SEEK_STEP_MS)
    fun onForward() = player.seekBy(SEEK_STEP_MS)
    fun onSeek(positionMs: Long) = player.seekTo(positionMs)
    fun onToggleShuffle() = toggleShuffle()
    fun onCycleRepeat() = cycleRepeat()
    fun onVolumeChange(value: Int) = volume.setVolume(value)
    fun refreshVolume() = volume.refresh()

    fun onVisualizerModeChange(mode: VisualizerMode) {
        viewModelScope.launch { settings.setVisualizer(mode) }
    }

    /**
     * Reproduce una lista desde cualquier pantalla.
     * @param startIndex canción tocada (null = desde el principio / al azar).
     * @param shuffle    true para el botón "Aleatorio" de la lista.
     */
    fun play(songs: List<Song>, startIndex: Int? = null, shuffle: Boolean? = null) =
        playSongs(songs, startIndex, shuffle)
}
