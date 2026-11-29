package com.reproductor.musica.player.volume

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.reproductor.musica.domain.model.VolumeState
import com.reproductor.musica.domain.player.VolumeController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * =====================================================================
 * AndroidVolumeController — implementación de [VolumeController]
 * =====================================================================
 * Controla el volumen de MÚSICA del sistema (el mismo que los botones
 * físicos del teléfono). Usa un ContentObserver (patrón OBSERVER) para
 * enterarse si el usuario cambia el volumen con los botones, y así el
 * control de la pantalla se mantiene sincronizado.
 */
class AndroidVolumeController(context: Context) : VolumeController {

    private val audioManager = context.getSystemService(AudioManager::class.java)

    private val _volume = MutableStateFlow(read())
    override val volume: StateFlow<VolumeState> = _volume.asStateFlow()

    init {
        // Los cambios de volumen del sistema se notifican en Settings.System.
        context.contentResolver.registerContentObserver(
            Settings.System.CONTENT_URI, true,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) = refresh()
            },
        )
    }

    private fun read() = VolumeState(
        current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC),
        max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
    )

    override fun setVolume(value: Int) {
        // flags = 0 → sin mostrar la barra de volumen del sistema.
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, value.coerceIn(0, _volume.value.max), 0)
        refresh()
    }

    override fun refresh() {
        _volume.value = read()
    }
}
