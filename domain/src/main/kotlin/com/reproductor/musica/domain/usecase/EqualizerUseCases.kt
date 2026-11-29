package com.reproductor.musica.domain.usecase

import com.reproductor.musica.domain.model.EqualizerCapabilities
import com.reproductor.musica.domain.model.EqualizerPresets
import com.reproductor.musica.domain.model.Settings
import com.reproductor.musica.domain.player.AudioEffectsController
import com.reproductor.musica.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * =====================================================================
 * Casos de uso del ECUALIZADOR
 * =====================================================================
 * Flujo: la PANTALLA solo guarda preferencias → [SyncAudioEffectsUseCase]
 * escucha las preferencias y las aplica al hardware. Hay UNA sola fuente
 * de verdad (las preferencias) y lo que se ve siempre coincide con lo
 * que suena.
 */

/**
 * Mantiene el ecualizador del teléfono sincronizado con las preferencias.
 * Se inicia una vez al abrir la app (desde AppContainer).
 * También re-aplica todo cuando el audio arranca de nuevo (nueva sesión).
 */
class SyncAudioEffectsUseCase(
    private val settings: SettingsRepository,
    private val effects: AudioEffectsController,
) {
    operator fun invoke(scope: CoroutineScope): Job =
        combine(settings.settings, effects.capabilities.filterNotNull()) { s, caps -> s to caps }
            .onEach { (s, caps) ->
                effects.setBandLevels(EqualizerPresets.resolveLevels(s, caps))
                effects.setBassBoost(if (caps.bassBoostSupported) s.bassBoost else 0)
                // El amplificador NO depende del interruptor del ecualizador.
                effects.setLoudnessGain(if (caps.loudnessSupported) s.loudnessGain else 0)
                effects.setEqualizerEnabled(s.eqEnabled)
            }
            .launchIn(scope)
}

/** Elige un ajuste predefinido. */
class SelectEqualizerPresetUseCase(private val settings: SettingsRepository) {
    suspend operator fun invoke(presetKey: String) = settings.setEqPreset(presetKey)
}

/**
 * Mueve una banda a mano. Regla: al tocar una banda se pasa al modo
 * "Personalizado", partiendo de los niveles que se estaban oyendo.
 */
class SetEqualizerBandUseCase(private val settings: SettingsRepository) {
    suspend operator fun invoke(caps: EqualizerCapabilities, band: Int, levelMb: Int) {
        val current: Settings = settings.settings.first()
        val levels = EqualizerPresets.resolveLevels(current, caps).toMutableList()
        if (band !in levels.indices) return
        levels[band] = levelMb.coerceIn(caps.minLevel, caps.maxLevel)
        settings.setEqCustomLevels(levels)
        settings.setEqPreset(EqualizerPresets.CUSTOM_KEY)
    }
}
