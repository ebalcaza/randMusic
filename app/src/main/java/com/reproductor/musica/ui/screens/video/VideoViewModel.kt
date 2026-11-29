package com.reproductor.musica.ui.screens.video

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reproductor.musica.domain.model.Video
import com.reproductor.musica.domain.model.VideoLibrary
import com.reproductor.musica.domain.model.VideoPlaybackState
import com.reproductor.musica.domain.player.VideoPlayer
import com.reproductor.musica.domain.usecase.VideoUseCases
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * =====================================================================
 * VideoViewModel — biblioteca y reproducción de videos (fix3)
 * =====================================================================
 * Compartido por las pantallas de videos (lista, carpeta y reproductor);
 * se crea una vez en AppNavHost. Las reglas (pausar la música, ciclo de
 * velocidades) están en los casos de uso de :domain.
 */
class VideoViewModel(
    private val useCases: VideoUseCases,
    private val player: VideoPlayer,
) : ViewModel() {

    val library: StateFlow<VideoLibrary> = useCases.observe()
    val isLoading: StateFlow<Boolean> = useCases.observe.isLoading()
    val playback: StateFlow<VideoPlaybackState> = player.state

    /** Vuelve a leer los videos (al abrir la pantalla o al dar permiso). */
    fun refresh() {
        viewModelScope.launch { useCases.refresh() }
    }

    /** Reproduce [videos] desde [index] (pausa la música). */
    fun play(videos: List<Video>, index: Int) = useCases.play(videos, index)

    fun onPlayPause() = useCases.togglePlayPause()
    fun onPause() = player.pause()
    fun onSeek(positionMs: Long) = player.seekTo(positionMs)
    fun onSeekBy(deltaMs: Long) = player.seekBy(deltaMs)
    fun onNext() = player.next()
    fun onPrevious() = player.previous()
    fun onCycleSpeed() = useCases.cycleSpeed()
    fun onToggleRepeat() = player.setRepeatOne(!player.state.value.repeatOne)

    /** Al salir del reproductor: libera el decodificador. */
    fun onClosePlayer() = player.release()

    override fun onCleared() {
        player.release()
    }

    companion object {
        /** Cuánto saltan los botones y el doble toque. */
        const val SEEK_STEP_MS = 10_000L
    }
}
