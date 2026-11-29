package com.reproductor.musica.ui.screens.equalizer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reproductor.musica.domain.model.EqualizerCapabilities
import com.reproductor.musica.domain.model.EqualizerPreset
import com.reproductor.musica.domain.model.EqualizerPresets
import com.reproductor.musica.domain.player.AudioEffectsController
import com.reproductor.musica.domain.repository.SettingsRepository
import com.reproductor.musica.domain.usecase.SelectEqualizerPresetUseCase
import com.reproductor.musica.domain.usecase.SetEqualizerBandUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Una banda tal como se dibuja: etiqueta de frecuencia y nivel actual. */
data class BandUi(val label: String, val level: Int)

/** Estado completo de la pantalla del ecualizador. */
data class EqualizerUiState(
    /** null = el teléfono aún no entregó el ecualizador (o no lo soporta). */
    val capabilities: EqualizerCapabilities? = null,
    val enabled: Boolean = true,
    val presets: List<EqualizerPreset> = EqualizerPresets.ALL,
    val selectedPresetKey: String = EqualizerPresets.FLAT.key,
    val bands: List<BandUi> = emptyList(),
    val bassBoost: Int = 0,
    /** Amplificador de volumen en milibeles (0 = apagado). */
    val loudnessGain: Int = 0,
)

/**
 * =====================================================================
 * EqualizerViewModel — ecualización predefinida o personalizada
 * =====================================================================
 * Esta pantalla SOLO guarda preferencias. Quien aplica los cambios al
 * audio real es SyncAudioEffectsUseCase (dominio), que las observa.
 */
class EqualizerViewModel(
    private val settings: SettingsRepository,
    effects: AudioEffectsController,
    private val selectPreset: SelectEqualizerPresetUseCase,
    private val setBand: SetEqualizerBandUseCase,
) : ViewModel() {

    val uiState: StateFlow<EqualizerUiState> =
        combine(settings.settings, effects.capabilities) { s, caps ->
            EqualizerUiState(
                capabilities = caps,
                enabled = s.eqEnabled,
                selectedPresetKey = s.eqPresetKey,
                bands = caps?.let {
                    val levels = EqualizerPresets.resolveLevels(s, it)
                    it.bandCenterHz.mapIndexed { i, hz -> BandUi(EqualizerPresets.formatHz(hz), levels[i]) }
                }.orEmpty(),
                bassBoost = s.bassBoost,
                loudnessGain = s.loudnessGain,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EqualizerUiState())

    fun onToggleEnabled(enabled: Boolean) = viewModelScope.launch { settings.setEqEnabled(enabled) }
    fun onPresetSelected(key: String) = viewModelScope.launch { selectPreset(key) }
    fun onBassBoostChange(value: Int) = viewModelScope.launch { settings.setBassBoost(value) }
    fun onLoudnessChange(gainMb: Int) = viewModelScope.launch { settings.setLoudnessGain(gainMb) }

    /** Se llama al SOLTAR el control de una banda (no en cada movimiento). */
    fun onBandChanged(band: Int, levelMb: Int) {
        val caps = uiState.value.capabilities ?: return
        viewModelScope.launch { setBand(caps, band, levelMb) }
    }
}
