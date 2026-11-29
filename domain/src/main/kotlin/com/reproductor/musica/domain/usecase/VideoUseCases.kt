package com.reproductor.musica.domain.usecase

import com.reproductor.musica.domain.library.VideoOrganizer
import com.reproductor.musica.domain.model.Video
import com.reproductor.musica.domain.model.VideoLibrary
import com.reproductor.musica.domain.model.VideoPlaybackState
import com.reproductor.musica.domain.player.MusicPlayer
import com.reproductor.musica.domain.player.VideoPlayer
import com.reproductor.musica.domain.repository.VideoRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * =====================================================================
 * Casos de uso de VIDEO (fix3: "el reproductor podrá reproducir videos")
 * =====================================================================
 * Regla principal: música y video NO suenan a la vez. Al empezar un
 * video se pausa la música (la canción queda donde estaba).
 */

/** Observa los videos organizados. */
class ObserveVideosUseCase(private val repo: VideoRepository) {
    operator fun invoke(): StateFlow<VideoLibrary> = repo.videos
    fun isLoading(): StateFlow<Boolean> = repo.isLoading
}

/** Vuelve a leer los videos del teléfono. */
class RefreshVideosUseCase(private val repo: VideoRepository) {
    suspend operator fun invoke() = repo.refresh()
}

/**
 * Reproduce una lista de videos desde [startIndex].
 * Pausa la música antes, para que no se mezclen los sonidos.
 */
class PlayVideosUseCase(
    private val videoPlayer: VideoPlayer,
    private val musicPlayer: MusicPlayer,
) {
    operator fun invoke(videos: List<Video>, startIndex: Int) {
        if (videos.isEmpty()) return
        if (musicPlayer.state.value.isPlaying) musicPlayer.pause()
        videoPlayer.setQueue(videos, startIndex.coerceIn(0, videos.lastIndex))
    }
}

/** Play/pausa del video. Al reanudar también se pausa la música. */
class ToggleVideoPlayPauseUseCase(
    private val videoPlayer: VideoPlayer,
    private val musicPlayer: MusicPlayer,
) {
    operator fun invoke() {
        if (videoPlayer.state.value.isPlaying) {
            videoPlayer.pause()
        } else {
            if (musicPlayer.state.value.isPlaying) musicPlayer.pause()
            videoPlayer.play()
        }
    }
}

/** Pasa a la siguiente velocidad (0.5x → 0.75x → 1x → 1.25x → 1.5x → 2x → 0.5x). */
class CycleVideoSpeedUseCase(private val videoPlayer: VideoPlayer) {
    operator fun invoke() =
        videoPlayer.setSpeed(VideoOrganizer.nextSpeed(videoPlayer.state.value.speed, VideoPlaybackState.SPEEDS))
}

/** Fachada: todo lo que la interfaz necesita para videos. */
class VideoUseCases(
    val observe: ObserveVideosUseCase,
    val refresh: RefreshVideosUseCase,
    val play: PlayVideosUseCase,
    val togglePlayPause: ToggleVideoPlayPauseUseCase,
    val cycleSpeed: CycleVideoSpeedUseCase,
)
