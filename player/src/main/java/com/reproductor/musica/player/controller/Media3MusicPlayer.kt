package com.reproductor.musica.player.controller

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.reproductor.musica.domain.model.NowPlaying
import com.reproductor.musica.domain.model.PlaybackState
import com.reproductor.musica.domain.model.RepeatMode
import com.reproductor.musica.domain.model.Song
import com.reproductor.musica.domain.player.MusicPlayer
import com.reproductor.musica.player.service.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * =====================================================================
 * Media3MusicPlayer — implementación de [MusicPlayer]
 * =====================================================================
 * Patrón FACADE: esconde la complejidad de Media3 (MediaController,
 * SessionToken, MediaItem, listeners...) detrás de métodos simples.
 *
 * Patrón PROXY "perezoso": si se pide una acción antes de que el
 * controlador esté conectado al servicio, la acción se guarda en una
 * cola y se ejecuta apenas se conecta.
 *
 * Todo corre en el hilo principal (requisito de MediaController).
 */
class Media3MusicPlayer(private val context: Context) : MusicPlayer {

    /** Tareas propias (conectar, actualizar la barra de progreso). Hilo principal. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    /** Conexión con PlaybackService (null mientras no está conectado). */
    private var controller: MediaController? = null
    /** Conexión en curso (para no abrir dos a la vez). */
    private var connectJob: Job? = null
    /** Tarea que refresca la posición mientras suena. */
    private var progressJob: Job? = null
    /** Acciones pedidas antes de conectar: se ejecutan al conectar (patrón Proxy). */
    private val pending = ArrayDeque<(MediaController) -> Unit>()

    init {
        connect()
    }

    // -----------------------------------------------------------------
    // Conexión con PlaybackService
    // -----------------------------------------------------------------

    private fun connect() {
        if (controller != null || connectJob?.isActive == true) return
        connectJob = scope.launch {
            val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val c = MediaController.Builder(context, token).buildAsync().await()
            controller = c
            c.addListener(listener)
            publishState()
            // Ejecuta las acciones que esperaban la conexión.
            while (pending.isNotEmpty()) pending.removeFirst().invoke(c)
        }
    }

    /** Ejecuta [block] ahora si hay conexión; si no, lo encola. */
    private fun withController(block: (MediaController) -> Unit) {
        val c = controller
        if (c != null && c.isConnected) block(c) else {
            if (c != null && !c.isConnected) controller = null // el servicio murió: reconectar
            pending += block
            connect()
        }
    }

    /** Patrón OBSERVER: Media3 nos avisa de cada cambio. */
    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publishState()
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) updateProgressTicker(player.isPlaying)
        }
    }

    /** Mientras suena, actualiza la posición 2 veces por segundo (barra de progreso). */
    private fun updateProgressTicker(playing: Boolean) {
        progressJob?.cancel()
        if (!playing) return
        progressJob = scope.launch {
            while (isActive) {
                publishState()
                delay(500)
            }
        }
    }

    /** Traduce el estado de Media3 al modelo del dominio. */
    private fun publishState() {
        val c = controller ?: return
        val item = c.currentMediaItem
        val md = c.mediaMetadata
        _state.value = PlaybackState(
            nowPlaying = item?.let {
                NowPlaying(
                    songId = it.mediaId.toLongOrNull() ?: -1,
                    title = md.title?.toString().orEmpty(),
                    // md.artist es el texto armado para el bloqueo; el original va en extras.
                    artist = md.extras?.getString(EXTRA_ARTIST) ?: md.albumArtist?.toString() ?: md.artist?.toString().orEmpty(),
                    album = md.albumTitle?.toString().orEmpty(),
                    artUri = md.artworkUri?.toString(),
                )
            },
            isPlaying = c.isPlaying,
            positionMs = c.currentPosition.coerceAtLeast(0),
            durationMs = c.duration.takeIf { it != C.TIME_UNSET } ?: 0,
            shuffleEnabled = c.shuffleModeEnabled,
            repeatMode = when (c.repeatMode) {
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                else -> RepeatMode.OFF
            },
            hasNext = c.hasNextMediaItem(),
            hasPrevious = c.hasPreviousMediaItem(),
        )
    }

    // -----------------------------------------------------------------
    // Operaciones del contrato MusicPlayer
    // -----------------------------------------------------------------

    override fun setQueue(songs: List<Song>, startIndex: Int, playWhenReady: Boolean) = withController { c ->
        c.setMediaItems(songs.map { it.toMediaItem() }, startIndex, 0L)
        c.prepare()
        if (playWhenReady) c.play()
    }

    override fun play() = withController { c ->
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
        c.play()
    }

    override fun pause() = withController { it.pause() }

    override fun stop() = withController { c ->
        c.pause()
        c.seekTo(0)
    }

    override fun next() = withController { it.seekToNextMediaItem() }

    /** Si la canción lleva más de 3 s, vuelve al inicio; si no, va a la anterior. */
    override fun previous() = withController { it.seekToPrevious() }

    override fun seekTo(positionMs: Long) = withController { it.seekTo(positionMs) }

    override fun seekBy(deltaMs: Long) = withController { c ->
        val max = c.duration.takeIf { it != C.TIME_UNSET } ?: Long.MAX_VALUE
        c.seekTo((c.currentPosition + deltaMs).coerceIn(0, max))
    }

    override fun setShuffleEnabled(enabled: Boolean) = withController { it.shuffleModeEnabled = enabled }

    override fun reshuffle() = withController {
        it.sendCustomCommand(SessionCommand(PlaybackService.CMD_RESHUFFLE, Bundle.EMPTY), Bundle.EMPTY)
    }

    override fun setRepeatMode(mode: RepeatMode) = withController {
        it.repeatMode = when (mode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    /** Adapter: Song del dominio → MediaItem de Media3. */
    private fun Song.toMediaItem(): MediaItem {
        val fileUri = Uri.parse(uri)
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(fileUri)
            // La URI viaja aquí porque localConfiguration no cruza al servicio.
            .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(fileUri).build())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    // Android 13+ solo muestra título y "artista" en la pantalla de
                    // bloqueo: ahí va "Artista · Álbum · Año" para dar más detalle.
                    .setArtist(lockScreenSubtitle())
                    .setAlbumArtist(artist)
                    .setAlbumTitle(album)
                    .setGenre(genre.takeIf { it != Song.UNKNOWN })
                    .setReleaseYear(year.takeIf { it > 0 })
                    .setTrackNumber(track.takeIf { it > 0 })
                    .setArtworkUri(Uri.parse(artUri))
                    // El artista ORIGINAL viaja aparte para que la app lo muestre bien.
                    .setExtras(Bundle().apply { putString(EXTRA_ARTIST, artist) })
                    .build()
            )
            .build()
    }

    /** "Artista · Álbum · 2019" (omite lo desconocido). */
    private fun Song.lockScreenSubtitle(): String =
        listOfNotNull(
            artist.takeIf { it != Song.UNKNOWN },
            album.takeIf { it != Song.UNKNOWN },
            year.takeIf { it > 0 }?.toString(),
        ).joinToString(" · ").ifEmpty { artist }

    private companion object {
        /** Clave del artista original dentro de MediaMetadata.extras. */
        const val EXTRA_ARTIST = "com.reproductor.musica.ARTIST"
    }
}
