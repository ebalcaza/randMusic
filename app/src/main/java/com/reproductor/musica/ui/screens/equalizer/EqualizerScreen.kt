package com.reproductor.musica.ui.screens.equalizer

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.domain.model.EqualizerPresets
import com.reproductor.musica.domain.model.Settings
import com.reproductor.musica.ui.components.AppTopBar
import com.reproductor.musica.ui.components.EmptyState
import com.reproductor.musica.ui.components.GlassPanel
import com.reproductor.musica.ui.components.GradientScreen
import com.reproductor.musica.ui.components.alternatingRowColor
import com.reproductor.musica.ui.theme.LocalPalette

/**
 * =====================================================================
 * EqualizerScreen — sección de ecualización
 * =====================================================================
 *  - Interruptor encendido/apagado.
 *  - Ajustes predefinidos (Rock, Pop, Jazz...) + "Personalizado".
 *  - Una barra por banda de frecuencia (al moverla se pasa a Personalizado).
 *  - Refuerzo de graves (si el teléfono lo soporta).
 *  - Amplificador de volumen (independiente del interruptor del ecualizador).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(state: EqualizerUiState, vm: EqualizerViewModel, onBack: () -> Unit) {
    val palette = LocalPalette.current
    val caps = state.capabilities

    GradientScreen(mosaicSeed = 7) {
        AppTopBar(title = "Ecualizador", onBack = onBack) {
            Switch(
                checked = state.enabled,
                onCheckedChange = { vm.onToggleEnabled(it) },
                colors = SwitchDefaults.colors(checkedTrackColor = palette.primary),
                modifier = Modifier.padding(end = 12.dp),
            )
        }
        if (caps == null) {
            EmptyState("El ecualizador se activa al reproducir música.\nSi no aparece, este teléfono no lo soporta.")
            return@GradientScreen
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp),
        ) {
            // ---------- Amplificador de volumen ----------
            // Funciona aunque el ecualizador esté apagado (interruptor de arriba).
            if (caps.loudnessSupported) {
                LoudnessPanel(gainMb = state.loudnessGain, onChange = vm::onLoudnessChange)
                Spacer(Modifier.height(12.dp))
            }

            // ---------- Ajustes predefinidos ----------
            GlassPanel(Modifier.fillMaxWidth(), title = "Ajustes predefinidos") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.presets.forEach { preset ->
                        PresetChip(preset.name, state.selectedPresetKey == preset.key) { vm.onPresetSelected(preset.key) }
                    }
                    PresetChip("Personalizado", state.selectedPresetKey == EqualizerPresets.CUSTOM_KEY) {
                        vm.onPresetSelected(EqualizerPresets.CUSTOM_KEY)
                    }
                }
            }

            // ---------- Bandas ----------
            Spacer(Modifier.height(12.dp))
            GlassPanel(Modifier.fillMaxWidth(), title = "Bandas (mové una para crear tu propio ajuste)") {
                // Valor provisional mientras se arrastra; se guarda al soltar.
                val dragging = remember { mutableStateMapOf<Int, Float>() }
                state.bands.forEachIndexed { i, band ->
                    val value = dragging[i] ?: band.level.toFloat()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(alternatingRowColor(i))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(band.label, color = palette.text, modifier = Modifier.width(64.dp), fontSize = 13.sp)
                        Slider(
                            value = value,
                            onValueChange = { dragging[i] = it },
                            onValueChangeFinished = {
                                dragging.remove(i)?.let { vm.onBandChanged(i, it.toInt()) }
                            },
                            valueRange = caps.minLevel.toFloat()..caps.maxLevel.toFloat(),
                            enabled = state.enabled,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = palette.primary,
                                activeTrackColor = palette.primary,
                                inactiveTrackColor = palette.complementary.copy(alpha = 0.3f),
                            ),
                        )
                        Text(
                            "%+.1f dB".format(value / 100f), color = palette.textSecondary,
                            fontSize = 12.sp, modifier = Modifier.width(64.dp).padding(start = 6.dp),
                        )
                    }
                }
            }

            // ---------- Refuerzo de graves ----------
            if (caps.bassBoostSupported) {
                Spacer(Modifier.height(12.dp))
                GlassPanel(Modifier.fillMaxWidth(), title = "Refuerzo de graves") {
                    var bass by remember(state.bassBoost) { mutableStateOf(state.bassBoost.toFloat()) }
                    Slider(
                        value = bass,
                        onValueChange = { bass = it },
                        onValueChangeFinished = { vm.onBassBoostChange(bass.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = state.enabled,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.complementary,
                            activeTrackColor = palette.complementary,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = palette.primary,
            selectedLabelColor = palette.onPrimary,
            labelColor = palette.text,
        ),
    )
}

/**
 * Amplificador de volumen: sube el sonido por ENCIMA del máximo del
 * teléfono (hasta +10 dB). 0 = apagado. Se guarda al soltar el control.
 * Con valores altos puede distorsionar: por eso el aviso.
 */
@Composable
private fun LoudnessPanel(gainMb: Int, onChange: (Int) -> Unit) {
    val palette = LocalPalette.current
    var value by remember(gainMb) { mutableStateOf(gainMb.toFloat()) }
    GlassPanel(Modifier.fillMaxWidth(), title = "Amplificador de volumen") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = palette.primary)
            Text(
                "Más fuerte que el máximo del teléfono",
                color = palette.textSecondary, fontSize = 13.sp,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            Text(
                if (value < 50f) "Apagado" else "+%.1f dB".format(value / 100f),
                color = if (value < 50f) palette.textSecondary else palette.primary,
                fontWeight = FontWeight.Bold, fontSize = 14.sp,
            )
        }
        Slider(
            value = value,
            onValueChange = { value = it },
            // Por debajo de +0.5 dB se apaga del todo.
            onValueChangeFinished = { onChange(if (value < 50f) 0 else value.toInt()) },
            valueRange = 0f..Settings.MAX_LOUDNESS_GAIN.toFloat(),
            steps = 19, // saltos de 0.5 dB
            colors = SliderDefaults.colors(
                thumbColor = palette.primary,
                activeTrackColor = palette.primary,
                inactiveTrackColor = palette.complementary.copy(alpha = 0.3f),
            ),
        )
        if (value > 600f) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = palette.complementary, modifier = Modifier.size(16.dp))
                Text(
                    "Con valores altos el sonido puede distorsionar. Cuidá tus oídos con auriculares.",
                    color = palette.complementary, fontSize = 12.sp,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}
