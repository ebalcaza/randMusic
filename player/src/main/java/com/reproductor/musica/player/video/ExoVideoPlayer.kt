package com.reproductor.musica.player.video

import android.content.Context
import android.net.Uri
import android.view.SurfaceView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.reproductor.musica.domain.model.Video
import com.reproductor.musica.domain.model.VideoPlaybackState
import com.reproductor.musica.domain.player.VideoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Dónde se dibuja el video. Es lo ÚNICO del reproductor de video que
 * depende de Android en la interfaz (una SurfaceView), por eso no está en
 * el contrato del dominio [VideoPlayer] sino aquí, en :player.
 */
interface VideoSurfaceBinder {
    /** Conecta la superficie donde se ve la imagen (null = desconectar). */
    fun setSurfaceView(view: SurfaceView?)
}

/**
 * =====================================================================
 * ExoVideoPlayer — implementación de [VideoPlayer] (fix3)
 * =====================================================================
 * Un ExoPlayer PROPIO para video, distinto del de la música (que vive en
 * PlaybackService). Motivos:
 *  - el video necesita una superficie de la pantalla; la música no.
 *  - al salir de la pantalla de video se libera todo ([release]) y la
 *    música no se entera.
 *
 * Audio: pide el "foco de audio" de Android; por eso, si la música estaba
 * sonando, el servicio de música se pausa solo (además el caso de uso
 * PlayVideosUseCase la pausa explícitamente).
 * El ecualizador NO se aplica a los videos (va atado a la sesión de audio
 * de la música).
 *
 * Formatos: los que lee ExoPlayer (MP4, MKV, WebM, 3GP, TS, MOV...) con
 * los decodificadores del teléfono (H.264, H.265, VP9, AV1 según modelo).
 *
 * Patrones: FACADE (esconde ExoPlayer) + OBSERVER (StateFlow de estado).
 * Todo en el hilo principal (requisito de ExoPlayer).
 */
class ExoVideoPlayer(private val context: Context) : VideoPlayer, VideoSurfaceBinder {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(VideoPlaybackState())
    override val state: StateFlow<VideoPlaybackState> = _state.asStateFlow()

    /** Motor actual; se crea al cargar videos y se destruye en [release]. */
    private var player: ExoPlayer? = null
    private var queue: List<Video> = emptyList()
    private var surfaceView: SurfaceView? = null
    private var progressJob: Job? = null
    private var lastError: String? = null

    // -----------------------------------------------------------------
    // Superficie
    // -----------------------------------------------------------------

    override fun setSurfaceView(view: SurfaceView?) {
        val old = surfaceView
        if (old === view) return
        if (old != null) player?.clearVideoSurfaceView(old)
        surfaceView = view
        if (view != null) player?.setVideoSurfaceView(view)
    }

    // -----------------------------------------------------------------
    // Contrato VideoPlayer
    // -----------------------------------------------------------------

    override fun setQueue(videos: List<Video>, startIndex: Int) {
        val p = player ?: createPlayer().also { player = it }
        queue = videos
        lastError = null
        p.setMediaItems(videos.map { it.toMediaItem() }, startIndex, 0L)
        p.prepare()
        p.play()
        publish()
    }

    override fun play() {
        val p = player ?: return
        // Después de un error o del final, hay que volver a preparar.
        if (p.playbackState == Player.STATE_IDLE) p.prepare()
        if (p.playbackState == Player.STATE_ENDED) p.seekTo(p.currentMediaItemIndex, 0)
        lastError = null
        p.play()
    }

    override fun pause() { player?.pause() }

    override fun seekTo(positionMs: Long) { player?.seekTo(positionMs.coerceAtLeast(0)) }

    override fun seekBy(deltaMs: Long) {
        val p = player ?: return
        val max = p.duration.takeIf { it != C.TIME_UNSET } ?: Long.MAX_VALUE
        p.seekTo((p.currentPosition + deltaMs).coerceIn(0, max))
        publish()
    }

    override fun next() { player?.takeIf { it.hasNextMediaItem() }?.seekToNextMediaItem() }

    /** Si el video lleva más de 3 s, vuelve al inicio; si no, va al anterior. */
    override fun previous() { player?.seekToPrevious() }

    override fun setSpeed(speed: Float) {
        player?.playbackParameters = PlaybackParameters(speed)
        publish()
    }

    override fun setRepeatOne(enabled: Boolean) {
        player?.repeatMode = if (enabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        publish()
    }

    override fun release() {
        progressJob?.cancel()
        surfaceView?.let { player?.clearVideoSurfaceView(it) }
        player?.release()
        player = null
        queue = emptyList()
        lastError = null
        _state.value = VideoPlaybackState()
    }

    // -----------------------------------------------------------------
    // Interno
    // -----------------------------------------------------------------

    private fun createPlayer(): ExoPlayer =
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true) // pausa al desconectar auriculares
            .build()
            .also { p ->
                p.addListener(listener)
                surfaceView?.let(p::setVideoSurfaceView)
            }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish()
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) updateTicker(player.isPlaying)
        }

        override fun onPlayerError(error: PlaybackException) {
            lastError = when (error.errorCode) {
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ->
                    "Este teléfono no puede decodificar el formato de este video."
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ->
                    "Formato de archivo no soportado o archivo dañado."
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                    "El archivo ya no existe."
                else -> "No se pudo reproducir el video."
            }
            publish()
        }
    }

    /** Mientras se reproduce, actualiza la posición 4 veces por segundo. */
    private fun updateTicker(playing: Boolean) {
        progressJob?.cancel()
        if (!playing) return
        progressJob = scope.launch {
            while (isActive) {
                publish()
                delay(250)
            }
        }
    }

    /** Traduce el estado de ExoPlayer al modelo del dominio. */
    private fun publish() {
        val p = player ?: return
        val size = p.videoSize
        _state.value = VideoPlaybackState(
            current = queue.getOrNull(p.currentMediaItemIndex),
            isPlaying = p.isPlaying,
            isBuffering = p.playbackState == Player.STATE_BUFFERING,
            positionMs = p.currentPosition.coerceAtLeast(0),
            durationMs = p.duration.takeIf { it != C.TIME_UNSET } ?: 0,
            videoWidth = size.width,
            videoHeight = size.height,
            pixelRatio = size.pixelWidthHeightRatio.takeIf { it > 0f } ?: 1f,
            speed = p.playbackParameters.speed,
            repeatOne = p.repeatMode == Player.REPEAT_MODE_ONE,
            hasNext = p.hasNextMediaItem(),
            hasPrevious = p.hasPreviousMediaItem(),
            error = lastError,
        )
    }

    /** Adapter: Video del dominio → MediaItem de Media3. */
    private fun Video.toMediaItem(): MediaItem =
        MediaItem.Builder().setMediaId(id.toString()).setUri(Uri.parse(uri)).build()
}
