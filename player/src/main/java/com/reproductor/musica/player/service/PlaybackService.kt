package com.reproductor.musica.player.service

import android.app.PendingIntent
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.common.Player
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import com.reproductor.musica.domain.model.RepeatMode
import com.reproductor.musica.player.R
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.reproductor.musica.player.PlayerModule
import com.reproductor.musica.player.dsd.DsdExtractor
import kotlin.random.Random

/**
 * =====================================================================
 * PlaybackService — el motor que reproduce la música
 * =====================================================================
 * Es un "servicio": sigue funcionando con la pantalla apagada o si el
 * usuario cambia de app. Contiene:
 *  - ExoPlayer: reproduce mp3, wav, flac, ogg, opus, aac, m4a, etc.
 *    + DSD (.dsf/.dff) gracias a [DsdExtractor] (lo convierte a PCM).
 *  - MediaSession: publica la reproducción al sistema → notificación
 *    con controles, pantalla de bloqueo, auriculares Bluetooth.
 *
 * La interfaz NUNCA habla con ExoPlayer directamente: lo hace a través de
 * Media3MusicPlayer (un MediaController conectado a esta sesión).
 *
 * Pantalla de bloqueo / notificación (fix3b): título, "Artista · Álbum · Año"
 * (lo arma Media3MusicPlayer), portada con respaldo ([FallbackArtworkLoader]),
 * barra de progreso (la pone Android sola), botones Aleatorio y Repetir con su
 * estado ([lockScreenButtons]) e ícono propio en la barra de notificaciones.
 *
 * TIP: para cambiar los botones extra, editá [lockScreenButtons].
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    companion object {
        /**
         * Comando propio "mezclar de nuevo" (patrón COMMAND).
         * Lo envía Media3MusicPlayer.reshuffle() para que el orden
         * aleatorio sea SIEMPRE distinto.
         */
        const val CMD_RESHUFFLE = "com.reproductor.musica.RESHUFFLE"

        /** Botón "Aleatorio" de la pantalla de bloqueo / notificación. */
        const val CMD_TOGGLE_SHUFFLE = "com.reproductor.musica.TOGGLE_SHUFFLE"

        /** Botón "Repetir" de la pantalla de bloqueo / notificación. */
        const val CMD_CYCLE_REPEAT = "com.reproductor.musica.CYCLE_REPEAT"

        /** Comandos propios que se habilitan a todos los controladores. */
        private val CUSTOM_COMMANDS = listOf(CMD_RESHUFFLE, CMD_TOGGLE_SHUFFLE, CMD_CYCLE_REPEAT)
    }

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()

        // Id de sesión de audio propio: permite conectar ecualizador y visualizador.
        val audioSessionId = getSystemService(AudioManager::class.java).generateAudioSessionId()

        val player = ExoPlayer.Builder(this)
            // Formatos de ExoPlayer + DSD (.dsf / .dff).
            .setMediaSourceFactory(DefaultMediaSourceFactory(this, DsdExtractor.FACTORY))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true, // pausa si entra una llamada u otra app suena
            )
            .setHandleAudioBecomingNoisy(true) // pausa al desconectar los auriculares
            .setWakeMode(C.WAKE_MODE_LOCAL)    // el CPU no se duerme mientras suena
            .build()
        player.audioSessionId = audioSessionId

        // Conecta ecualizador/visualizador a esta sesión de audio.
        PlayerModule.get(this).effectsImpl.attach(audioSessionId)

        // Al tocar la notificación se abre la app (sin depender de :app).
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        val builder = MediaSession.Builder(this, player)
            .setCallback(SessionCallback(player))
            // Pantalla de bloqueo: portada siempre (CD de RandMusic si la canción no tiene).
            .setBitmapLoader(CacheBitmapLoader(FallbackArtworkLoader(this, DataSourceBitmapLoader(this))))
            // Botones Aleatorio y Repetir junto a anterior/play/siguiente.
            .setCustomLayout(lockScreenButtons(player))
        if (launch != null) {
            builder.setSessionActivity(
                PendingIntent.getActivity(
                    this, 0, launch,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            )
        }
        mediaSession = builder.build()

        // Ícono propio (nota musical) en la barra de notificaciones.
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).build().apply {
                setSmallIcon(R.drawable.ic_stat_randmusic)
            }
        )

        // Si cambian aleatorio/repetir (desde la app o desde el bloqueo), se
        // actualizan los íconos de esos botones.
        player.addListener(object : Player.Listener {
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = refreshButtons(player)
            override fun onRepeatModeChanged(repeatMode: Int) = refreshButtons(player)
        })
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    /** Si cierran la app desde "recientes" y no suena nada, se detiene el servicio. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        PlayerModule.get(this).effectsImpl.release()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    /** Respuestas de la sesión a los pedidos de los controladores. */
    private inner class SessionCallback(private val player: ExoPlayer) : MediaSession.Callback {

        /** Habilita nuestro comando propio para los controladores. */
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .apply { CUSTOM_COMMANDS.forEach { add(SessionCommand(it, Bundle.EMPTY)) } }
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                CMD_RESHUFFLE -> reshuffle(player)
                CMD_TOGGLE_SHUFFLE -> {
                    // Misma regla que ToggleShuffleUseCase: al ACTIVAR, siempre un orden nuevo.
                    val enable = !player.shuffleModeEnabled
                    player.shuffleModeEnabled = enable
                    if (enable) reshuffle(player)
                }
                CMD_CYCLE_REPEAT -> player.repeatMode = player.repeatMode.toDomain().next().toMedia3()
                else -> return super.onCustomCommand(session, controller, customCommand, args)
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            return super.onCustomCommand(session, controller, customCommand, args)
        }

        /**
         * Los MediaItem que llegan del controlador pierden la URI del archivo;
         * se reconstruye desde requestMetadata.mediaUri.
         */
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> {
            val resolved = mediaItems.map { item ->
                val uri = item.requestMetadata.mediaUri
                if (item.localConfiguration == null && uri != null) item.buildUpon().setUri(uri).build()
                else item
            }.toMutableList()
            return Futures.immediateFuture(resolved)
        }
    }

    // -----------------------------------------------------------------
    // Botones extra de la pantalla de bloqueo / notificación
    // -----------------------------------------------------------------

    /**
     * Aleatorio y Repetir, con el ícono según su estado actual.
     * Android 13+ muestra hasta 2 botones propios junto a anterior/play/siguiente.
     * Los íconos los trae Media3 (CommandButton.ICON_*).
     * TIP: para agregar otro (ej. +10 s), sumalo aquí y manejalo en onCustomCommand.
     */
    private fun lockScreenButtons(player: Player): List<CommandButton> {
        val shuffleOn = player.shuffleModeEnabled
        val shuffle = CommandButton.Builder(if (shuffleOn) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF)
            .setDisplayName(if (shuffleOn) "Aleatorio: activado" else "Aleatorio: desactivado")
            .setSessionCommand(SessionCommand(CMD_TOGGLE_SHUFFLE, Bundle.EMPTY))
            .build()
        val mode = player.repeatMode.toDomain()
        val repeat = CommandButton.Builder(
            when (mode) {
                RepeatMode.OFF -> CommandButton.ICON_REPEAT_OFF
                RepeatMode.ALL -> CommandButton.ICON_REPEAT_ALL
                RepeatMode.ONE -> CommandButton.ICON_REPEAT_ONE
            }
        )
            .setDisplayName(mode.label)
            .setSessionCommand(SessionCommand(CMD_CYCLE_REPEAT, Bundle.EMPTY))
            .build()
        return listOf(shuffle, repeat)
    }

    private fun refreshButtons(player: Player) {
        mediaSession?.setCustomLayout(lockScreenButtons(player))
    }

    /** Modo de repetición de Media3 → dominio (para reusar RepeatMode.next()). */
    private fun Int.toDomain(): RepeatMode = when (this) {
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        else -> RepeatMode.OFF
    }

    private fun RepeatMode.toMedia3(): Int = when (this) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }

    /**
     * Orden aleatorio NUEVO en cada llamada: la canción actual queda
     * primera y el resto se mezcla al azar (no se saltea ninguna).
     */
    private fun reshuffle(player: ExoPlayer) {
        val count = player.mediaItemCount
        if (count == 0) return
        val current = player.currentMediaItemIndex.coerceIn(0, count - 1)
        val random = Random(System.nanoTime())
        val others = (0 until count).filter { it != current }.shuffled(random)
        val order = (listOf(current) + others).toIntArray()
        player.setShuffleOrder(DefaultShuffleOrder(order, random.nextLong()))
    }
}
