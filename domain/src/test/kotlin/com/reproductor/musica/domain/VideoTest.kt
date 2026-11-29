package com.reproductor.musica.domain

import com.reproductor.musica.domain.library.VideoOrganizer
import com.reproductor.musica.domain.model.PlaybackState
import com.reproductor.musica.domain.model.RepeatMode
import com.reproductor.musica.domain.model.Song
import com.reproductor.musica.domain.model.Video
import com.reproductor.musica.domain.model.VideoPlaybackState
import com.reproductor.musica.domain.player.MusicPlayer
import com.reproductor.musica.domain.player.VideoPlayer
import com.reproductor.musica.domain.usecase.CycleVideoSpeedUseCase
import com.reproductor.musica.domain.usecase.PlayVideosUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Tests de videos (fix3). gradlew :domain:test */
class VideoTest {

    private fun video(id: Long, title: String, folder: String = "Camera", date: Long = id, w: Int = 1920, h: Int = 1080) =
        Video(id, "v$id", title, folder, 60_000, w, h, 1000, date, "video/mp4")

    private class FakeMusic : MusicPlayer {
        override val state = MutableStateFlow(PlaybackState(isPlaying = true))
        override fun setQueue(songs: List<Song>, startIndex: Int, playWhenReady: Boolean) {}
        override fun play() { state.value = state.value.copy(isPlaying = true) }
        override fun pause() { state.value = state.value.copy(isPlaying = false) }
        override fun stop() {}
        override fun next() {}
        override fun previous() {}
        override fun seekTo(positionMs: Long) {}
        override fun seekBy(deltaMs: Long) {}
        override fun setShuffleEnabled(enabled: Boolean) {}
        override fun reshuffle() {}
        override fun setRepeatMode(mode: RepeatMode) {}
    }

    private class FakeVideo : VideoPlayer {
        override val state = MutableStateFlow(VideoPlaybackState())
        var queue: List<Video> = emptyList()
        var start = -1
        override fun setQueue(videos: List<Video>, startIndex: Int) { queue = videos; start = startIndex }
        override fun play() {}
        override fun pause() {}
        override fun seekTo(positionMs: Long) {}
        override fun seekBy(deltaMs: Long) {}
        override fun next() {}
        override fun previous() {}
        override fun setSpeed(speed: Float) { state.value = state.value.copy(speed = speed) }
        override fun setRepeatOne(enabled: Boolean) {}
        override fun release() {}
    }

    @Test
    fun `videos A-Z y carpetas con los mas nuevos primero`() {
        val lib = VideoOrganizer.organize(
            listOf(
                video(1, "zorro", "WhatsApp Video"),
                video(2, "Ávila", "Camera", date = 10),
                video(3, "boda", "Camera", date = 50),
            )
        )
        assertEquals(listOf("Ávila", "boda", "zorro"), lib.videos.map { it.title })
        assertEquals(listOf("Camera", "WhatsApp Video"), lib.folders.map { it.name })
        assertEquals(listOf("boda", "Ávila"), lib.folders.first().videos.map { it.title })
    }

    @Test
    fun `al reproducir un video se pausa la musica`() {
        val music = FakeMusic()
        val player = FakeVideo()
        PlayVideosUseCase(player, music)(listOf(video(1, "a"), video(2, "b")), startIndex = 5)
        assertFalse(music.state.value.isPlaying)
        assertEquals(1, player.start) // índice fuera de rango → se ajusta al último
    }

    @Test
    fun `velocidad recorre la lista y vuelve al principio`() {
        val player = FakeVideo()
        val cycle = CycleVideoSpeedUseCase(player)
        cycle(); assertEquals(1.25f, player.state.value.speed)
        player.setSpeed(2f); cycle()
        assertEquals(0.5f, player.state.value.speed)
    }

    @Test
    fun `calidad y proporcion`() {
        assertEquals("1080p", video(1, "a").qualityLabel)
        assertEquals("1080p", video(1, "a", w = 1080, h = 1920).qualityLabel) // vertical
        assertEquals("4K", video(1, "a", w = 3840, h = 2160).qualityLabel)
        assertEquals(16f / 9f, VideoPlaybackState().aspectRatio, 0.001f)
        assertEquals(0.5f, VideoPlaybackState(videoWidth = 100, videoHeight = 200).aspectRatio, 0.001f)
    }
}
