package com.reproductor.musica.player.effects

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Visualizer
import android.util.Log
import androidx.core.content.ContextCompat
import com.reproductor.musica.domain.audio.SpectrumAnalyzer
import com.reproductor.musica.domain.model.EqualizerCapabilities
import com.reproductor.musica.domain.model.VisualizerFrame
import com.reproductor.musica.domain.player.AudioEffectsController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest

/**
 * =====================================================================
 * AndroidAudioEffects — implementación de [AudioEffectsController]
 * =====================================================================
 * Usa los efectos de audio que trae Android:
 *  - Equalizer  → bandas de frecuencia (normalmente 5).
 *  - BassBoost  → refuerzo de graves.
 *  - LoudnessEnhancer → amplificador: sube el volumen por encima del
 *                 máximo normal (ganancia extra en milibeles).
 *  - Visualizer → datos para dibujar ondas y barras.
 *
 * Todos se "enganchan" al id de sesión de audio del reproductor, que
 * PlaybackService entrega con [attach].
 *
 * Patrón ADAPTER: traduce la API de Android (shorts, milihertz, bytes)
 * a los modelos limpios del dominio.
 *
 * TIP: para agregar otro efecto (ej. Virtualizer o PresetReverb), crealo
 * en [attach], liberalo en [release] y agregá su método al contrato
 * AudioEffectsController del dominio.
 */
class AndroidAudioEffects(private val context: Context) : AudioEffectsController {

    private companion object {
        const val TAG = "AudioEffects"
    }

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudness: LoudnessEnhancer? = null

    /** Id de la sesión de audio actual (0 = no hay reproductor). */
    private val sessionId = MutableStateFlow(0)

    private val _capabilities = MutableStateFlow<EqualizerCapabilities?>(null)
    override val capabilities: StateFlow<EqualizerCapabilities?> = _capabilities.asStateFlow()

    /** Lo llama PlaybackService al crear el reproductor. */
    fun attach(audioSessionId: Int) {
        release()
        equalizer = runCatching { Equalizer(0, audioSessionId) }
            .onFailure { Log.w(TAG, "Ecualizador no disponible", it) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, audioSessionId) }
            .onFailure { Log.w(TAG, "BassBoost no disponible", it) }.getOrNull()
        loudness = runCatching { LoudnessEnhancer(audioSessionId) }
            .onFailure { Log.w(TAG, "Amplificador no disponible", it) }.getOrNull()

        _capabilities.value = equalizer?.let { eq ->
            val range = eq.bandLevelRange // [min, max] en milibeles
            EqualizerCapabilities(
                // getCenterFreq devuelve milihertz → dividimos por 1000.
                bandCenterHz = (0 until eq.numberOfBands).map { eq.getCenterFreq(it.toShort()) / 1000 },
                minLevel = range[0].toInt(),
                maxLevel = range[1].toInt(),
                bassBoostSupported = bassBoost?.strengthSupported == true,
                loudnessSupported = loudness != null,
            )
        }
        sessionId.value = audioSessionId
    }

    /** Lo llama PlaybackService al destruirse. */
    fun release() {
        equalizer?.release(); equalizer = null
        bassBoost?.release(); bassBoost = null
        loudness?.release(); loudness = null
        _capabilities.value = null
        sessionId.value = 0
    }

    override fun setEqualizerEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled }
    }

    override fun setBandLevels(levels: List<Int>) {
        val eq = equalizer ?: return
        levels.forEachIndexed { band, level ->
            if (band < eq.numberOfBands) runCatching { eq.setBandLevel(band.toShort(), level.toShort()) }
        }
    }

    override fun setBassBoost(strength: Int) {
        runCatching { bassBoost?.setStrength(strength.coerceIn(0, 1000).toShort()) }
    }

    override fun setLoudnessGain(gainMb: Int) {
        val le = loudness ?: return
        runCatching {
            le.setTargetGain(gainMb.coerceAtLeast(0))
            // Apagado del todo cuando es 0 (no procesa el audio de gusto).
            le.enabled = gainMb > 0
        }
    }

    /**
     * Cuadros del visualizador. Si la sesión cambia (el servicio se
     * recreó), se reconecta automáticamente gracias a flatMapLatest.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun visualizerFrames(): Flow<VisualizerFrame> =
        sessionId.flatMapLatest { id -> if (id == 0 || !hasRecordPermission()) emptyFlow() else captureFrames(id) }

    private fun hasRecordPermission() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED

    /** Enciende el Visualizer mientras alguien observa; lo apaga al terminar. */
    private fun captureFrames(audioSessionId: Int): Flow<VisualizerFrame> = callbackFlow {
        val visualizer = runCatching { Visualizer(audioSessionId) }.getOrElse {
            Log.w(TAG, "Visualizer no disponible", it)
            close()
            return@callbackFlow
        }
        var lastWave = FloatArray(0)
        runCatching {
            visualizer.captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(1024)
            visualizer.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer?, bytes: ByteArray?, rate: Int) {
                        if (bytes != null) lastWave = SpectrumAnalyzer.toWaveform(bytes)
                    }

                    override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, rate: Int) {
                        if (fft != null) trySend(VisualizerFrame(lastWave, SpectrumAnalyzer.toBars(fft)))
                    }
                },
                Visualizer.getMaxCaptureRate() / 2, // ~10 cuadros por segundo
                /* waveform = */ true,
                /* fft = */ true,
            )
            visualizer.enabled = true
        }.onFailure { Log.w(TAG, "No se pudo iniciar el Visualizer", it) }

        awaitClose {
            runCatching { visualizer.enabled = false }
            visualizer.release()
        }
    }
}
