package com.reproductor.musica.domain

import com.reproductor.musica.domain.library.LibraryOrganizer
import com.reproductor.musica.domain.model.EqualizerCapabilities
import com.reproductor.musica.domain.model.EqualizerPresets
import com.reproductor.musica.domain.model.PlaybackState
import com.reproductor.musica.domain.model.RepeatMode
import com.reproductor.musica.domain.model.Settings
import com.reproductor.musica.domain.model.Song
import com.reproductor.musica.domain.player.MusicPlayer
import com.reproductor.musica.domain.usecase.PlaySongsUseCase
import com.reproductor.musica.domain.usecase.ToggleShuffleUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests del dominio: corren en la PC en segundos (no necesitan teléfono).
 * Ejecutar:  gradlew :domain:test
 * TIP: al agregar una regla de negocio nueva, agregá su test aquí.
 */
class DomainTest {

    private fun song(id: Long, title: String, album: Long = 1, track: Int = 0, year: Int = 0) = Song(
        id = id, uri = "u$id", title = title, artist = "A", album = "Disco $album",
        albumId = album, genre = "Rock", durationMs = 60_000, year = year, track = track,
        artUri = "", mimeType = "audio/mpeg",
    )

    /** Reproductor falso que solo registra lo que se le pide. */
    private class FakePlayer : MusicPlayer {
        override val state = MutableStateFlow(PlaybackState())
        var reshuffles = 0
        var lastQueue: List<Song> = emptyList()
        var lastStart = -1
        override fun setQueue(songs: List<Song>, startIndex: Int, playWhenReady: Boolean) {
            lastQueue = songs; lastStart = startIndex
        }
        override fun play() {}
        override fun pause() {}
        override fun stop() {}
        override fun next() {}
        override fun previous() {}
        override fun seekTo(positionMs: Long) {}
        override fun seekBy(deltaMs: Long) {}
        override fun setShuffleEnabled(enabled: Boolean) {
            state.value = state.value.copy(shuffleEnabled = enabled)
        }
        override fun reshuffle() { reshuffles++ }
        override fun setRepeatMode(mode: RepeatMode) {
            state.value = state.value.copy(repeatMode = mode)
        }
    }

    @Test
    fun `orden alfabetico ignora acentos y mayusculas`() {
        val lib = LibraryOrganizer.organize(listOf(song(1, "zeta"), song(2, "Árbol"), song(3, "arena")))
        // "Árbol" va antes que "arena" (arb < are) aunque tenga tilde y mayúscula.
        assertEquals(listOf("Árbol", "arena", "zeta"), lib.songs.map { it.title })
    }

    @Test
    fun `album ordena por pista y toma el anio`() {
        val lib = LibraryOrganizer.organize(listOf(song(1, "b", track = 2, year = 1999), song(2, "a", track = 1)))
        assertEquals(listOf(2L, 1L), lib.albums.single().songs.map { it.id })
        assertEquals(1999, lib.albums.single().year)
    }

    @Test
    fun `repetir cicla OFF ALL ONE`() {
        assertEquals(RepeatMode.ALL, RepeatMode.OFF.next())
        assertEquals(RepeatMode.ONE, RepeatMode.ALL.next())
        assertEquals(RepeatMode.OFF, RepeatMode.ONE.next())
    }

    @Test
    fun `activar aleatorio siempre mezcla de nuevo`() {
        val player = FakePlayer()
        val toggle = ToggleShuffleUseCase(player)
        toggle(); toggle(); toggle() // on, off, on
        assertEquals(2, player.reshuffles)
    }

    @Test
    fun `reproducir lista en aleatorio mezcla y respeta la cancion elegida`() {
        val player = FakePlayer()
        val songs = (1L..10L).map { song(it, "s$it") }
        PlaySongsUseCase(player)(songs, startIndex = 4, shuffle = true)
        assertEquals(4, player.lastStart)
        assertEquals(1, player.reshuffles)
        assertTrue(player.state.value.shuffleEnabled)
    }

    @Test
    fun `preset se adapta a las bandas del telefono`() {
        val caps = EqualizerCapabilities(listOf(60, 230, 910, 3600, 14000), -1500, 1500, true)
        val levels = EqualizerPresets.resolveLevels(Settings(eqPresetKey = "bass"), caps)
        assertEquals(800, levels[0])
        assertEquals(0, levels[4])
        val custom = EqualizerPresets.resolveLevels(
            Settings(eqPresetKey = EqualizerPresets.CUSTOM_KEY, eqCustomLevels = listOf(5000)), caps
        )
        assertEquals(listOf(1500, 0, 0, 0, 0), custom) // recorta al máximo y completa bandas
    }
}
