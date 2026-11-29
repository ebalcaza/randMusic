package com.reproductor.musica.domain.usecase

import com.reproductor.musica.domain.model.Song
import com.reproductor.musica.domain.player.MusicPlayer
import kotlin.random.Random

/**
 * =====================================================================
 * Casos de uso de REPRODUCCIÓN
 * =====================================================================
 * Aquí viven las reglas del requerimiento:
 *  "cuando seleccione el modo aleatorio, siempre saldrá un orden
 *   diferente de la lista de canciones que está seleccionada.
 *   Una lista puede ser todas las canciones, un álbum o una lista propia."
 */

/**
 * Reproduce una lista (todas, un álbum, un artista, un género o una lista propia).
 *
 * @param songs      canciones de la lista seleccionada.
 * @param startIndex canción tocada por el usuario; null = "reproducir la lista".
 * @param shuffle    true = botón "aleatorio" de la lista; null = mantener el modo actual.
 */
class PlaySongsUseCase(private val player: MusicPlayer) {
    operator fun invoke(songs: List<Song>, startIndex: Int? = null, shuffle: Boolean? = null) {
        if (songs.isEmpty()) return
        val shuffleOn = shuffle ?: player.state.value.shuffleEnabled
        // En aleatorio sin canción elegida, se empieza por una al azar.
        val start = startIndex ?: if (shuffleOn) Random.nextInt(songs.size) else 0

        player.setQueue(songs, start.coerceIn(0, songs.lastIndex))
        player.setShuffleEnabled(shuffleOn)
        // Cada lista nueva en aleatorio recibe un orden NUEVO.
        if (shuffleOn) player.reshuffle()
    }
}

/** Activa/desactiva el modo aleatorio. Al activarlo, SIEMPRE mezcla de nuevo. */
class ToggleShuffleUseCase(private val player: MusicPlayer) {
    operator fun invoke() {
        val enable = !player.state.value.shuffleEnabled
        player.setShuffleEnabled(enable)
        if (enable) player.reshuffle()
    }
}

/** Pasa al siguiente modo de repetición: sin repetir → lista → canción. */
class CycleRepeatModeUseCase(private val player: MusicPlayer) {
    operator fun invoke() = player.setRepeatMode(player.state.value.repeatMode.next())
}

/** Play si está en pausa, pausa si está sonando. */
class TogglePlayPauseUseCase(private val player: MusicPlayer) {
    operator fun invoke() = if (player.state.value.isPlaying) player.pause() else player.play()
}
