package com.reproductor.musica.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.ui.components.AppTopBar
import com.reproductor.musica.ui.components.GlassPanel
import com.reproductor.musica.ui.components.GradientScreen
import com.reproductor.musica.ui.components.LocalMosaic
import com.reproductor.musica.ui.theme.AppPalette
import com.reproductor.musica.ui.theme.AppPalettes
import com.reproductor.musica.ui.theme.LocalPalette
import com.reproductor.musica.ui.theme.MusicTheme

/**
 * =====================================================================
 * CustomThemeScreen — armar un tema con 5 colores propios
 * =====================================================================
 * 1. Vista previa en vivo del tema.
 * 2. Los 5 colores (Fondo, Paneles, Principal, Acento, Texto): se toca
 *    uno para editarlo.
 * 3. Selector: tono, saturación y brillo + colores rápidos.
 * 4. "Al azar": arma 5 colores que combinan (AppPalettes.randomCustomColors).
 * 5. Modo aleatorio: interruptor para colores nuevos cada vez que se abre la app.
 * 6. "Aplicar" guarda los colores y activa el tema "Personalizado".
 *
 * El resto de los colores (filas alternadas, degradés, texto secundario)
 * se calcula solo en AppPalettes.custom().
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomThemeScreen(
    initialColors: List<Color>,
    randomOnStart: Boolean,
    onRandomOnStartChange: (Boolean) -> Unit,
    onApply: (List<Color>) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalPalette.current
    val colors = remember { mutableStateListOf(*initialColors.toTypedArray()) }
    var slot by remember { mutableIntStateOf(0) }
    // Tono/saturación/brillo del color que se está editando.
    var hsv by remember { mutableStateOf(colors[0].toHsv()) }

    fun selectSlot(i: Int) { slot = i; hsv = colors[i].toHsv() }
    fun setColor(c: Color) { colors[slot] = c; hsv = c.toHsv() }
    fun setHsv(h: Float, s: Float, v: Float) {
        hsv = floatArrayOf(h, s, v)
        colors[slot] = Color.hsv(h, s, v)
    }

    val preview = AppPalettes.custom(colors.toList())

    GradientScreen(mosaicSeed = 11) {
        AppTopBar(title = "Tema personalizado", onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            // ---------- 1. Vista previa ----------
            ThemeLivePreview(preview)
            if (AppPalettes.contrast(preview.text, preview.background) < 4.5f) {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, null, tint = palette.complementary, modifier = Modifier.size(18.dp))
                    Text(
                        "El texto y el fondo se parecen mucho: puede costar leer.",
                        color = palette.complementary, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            // ---------- 2. Los 5 colores ----------
            Spacer(Modifier.height(12.dp))
            GlassPanel(Modifier.fillMaxWidth(), title = "Tus 5 colores (tocá uno para cambiarlo)") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AppPalettes.CUSTOM_SLOTS.forEachIndexed { i, name ->
                        Column(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectSlot(i) }
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .border(
                                        width = if (slot == i) 3.dp else 1.dp,
                                        color = if (slot == i) palette.primary else palette.text.copy(alpha = 0.3f),
                                        shape = CircleShape,
                                    )
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(colors[i])
                            )
                            Text(
                                name, fontSize = 11.sp,
                                color = if (slot == i) palette.text else palette.textSecondary,
                                fontWeight = if (slot == i) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            // ---------- 3. Selector de color ----------
            Spacer(Modifier.height(12.dp))
            GlassPanel(Modifier.fillMaxWidth(), title = "Color: ${AppPalettes.CUSTOM_SLOTS[slot]}") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors[slot])
                            .border(1.dp, palette.text.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    )
                    Text(
                        colors[slot].toHex(), color = palette.text, fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp),
                    )
                }
                val (h, s, v) = hsv.toList()
                SliderLabel("Tono")
                GradientSlider(
                    value = h, range = 0f..360f,
                    brush = Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) }),
                ) { setHsv(it, s, v) }
                SliderLabel("Intensidad")
                GradientSlider(
                    value = s, range = 0f..1f,
                    brush = Brush.horizontalGradient(listOf(Color.hsv(h, 0f, v), Color.hsv(h, 1f, v))),
                ) { setHsv(h, it, v) }
                SliderLabel("Brillo")
                GradientSlider(
                    value = v, range = 0f..1f,
                    brush = Brush.horizontalGradient(listOf(Color.Black, Color.hsv(h, s, 1f))),
                ) { setHsv(h, s, it) }

                SliderLabel("Colores rápidos")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QUICK_COLORS.forEach { c ->
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(1.dp, palette.text.copy(alpha = 0.3f), CircleShape)
                                .clickable { setColor(c) }
                        )
                    }
                }
            }

            // ---------- 4 y 5. Colores al azar ----------
            Spacer(Modifier.height(12.dp))
            GlassPanel(Modifier.fillMaxWidth(), title = "Colores al azar") {
                // Botón: arma 5 colores que combinan y los muestra en la vista previa
                // (se guardan recién al tocar "Aplicar").
                Button(
                    onClick = {
                        AppPalettes.randomCustomColors().forEachIndexed { i, c -> colors[i] = c }
                        hsv = colors[slot].toHsv()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.complementary,
                        contentColor = if (palette.complementary.luminance() > 0.45f) Color(0xFF111111) else Color.White,
                    ),
                ) {
                    Icon(Icons.Default.Casino, null, modifier = Modifier.size(20.dp))
                    Text("Generar colores al azar", Modifier.padding(start = 8.dp))
                }
                Text(
                    "Cada toque arma una combinación nueva que se lee bien. Si te gusta, tocá Aplicar.",
                    color = palette.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp),
                )
                // Interruptor del MODO ALEATORIO (se guarda al instante).
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Modo aleatorio", color = palette.text, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Colores nuevos cada vez que abrís RandMusic",
                            color = palette.textSecondary, fontSize = 12.sp,
                        )
                    }
                    Switch(
                        checked = randomOnStart,
                        onCheckedChange = { on ->
                            onRandomOnStartChange(on)
                            // Al encenderlo, ya se ven y se aplican colores nuevos.
                            if (on) {
                                AppPalettes.randomCustomColors().forEachIndexed { i, c -> colors[i] = c }
                                hsv = colors[slot].toHsv()
                                onApply(colors.toList())
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = palette.primary),
                    )
                }
            }

            // ---------- 6. Botones ----------
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        AppPalettes.CUSTOM_DEFAULTS.forEachIndexed { i, c -> colors[i] = c }
                        hsv = colors[slot].toHsv()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.complementary),
                ) { Text("Restablecer") }
                Button(
                    onClick = { onApply(colors.toList()); onBack() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                ) { Text("Aplicar") }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * Vista previa: una "mini pantalla" pintada con el tema que se está
 * armando (fondo, recuadro, canción sonando y botón play).
 */
@Composable
private fun ThemeLivePreview(p: AppPalette) {
    MusicTheme(p) {
        // Sin mosaico de la pantalla de afuera (es de otro tema).
        CompositionLocalProvider(LocalMosaic provides null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(p.backgroundGradient))
                    .padding(12.dp),
            ) {
                Text("Vista previa", color = p.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Box(
                    Modifier
                        .padding(vertical = 8.dp)
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.horizontalGradient(p.visualizerGradient))
                )
                GlassPanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(p.primary, p.complementary))),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Default.MusicNote, null, tint = p.onPrimary) }
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text("Canción de ejemplo", color = p.primary, fontWeight = FontWeight.SemiBold)
                            Text("Artista · Álbum", color = p.textSecondary, fontSize = 12.sp)
                        }
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(p.primary, p.complementary))),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Default.PlayArrow, null, tint = p.onPrimary) }
                    }
                    Spacer(Modifier.height(8.dp))
                    listOf(p.rowEven, p.rowOdd).forEachIndexed { i, row ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(row)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text("${i + 1}", color = p.textSecondary, fontSize = 12.sp)
                            Text(
                                "Otra canción", color = p.text, fontSize = 12.sp,
                                modifier = Modifier.weight(1f).padding(start = 10.dp),
                            )
                            Text("3:2${i + 4}", color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderLabel(text: String) {
    Text(
        text, color = LocalPalette.current.textSecondary, fontSize = 12.sp,
        modifier = Modifier.padding(top = 12.dp),
    )
}

/** Slider con la barra pintada con un degradé (para tono, intensidad y brillo). */
@Composable
private fun GradientSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    brush: Brush,
    onChange: (Float) -> Unit,
) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(brush)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
            ),
        )
    }
}

/** Paleta de colores de acceso rápido. */
private val QUICK_COLORS = listOf(
    0xFF000000, 0xFF0B0F0D, 0xFF1E1E2E, 0xFF263238, 0xFF5E6373, 0xFFB0BEC5, 0xFFF6F7FB, 0xFFFFFFFF,
    0xFFE53935, 0xFFFF7043, 0xFFFF9100, 0xFFFFD600, 0xFF1DB954, 0xFF00C853, 0xFF00E5B0, 0xFF26C6DA,
    0xFF2979FF, 0xFF5B3CC4, 0xFF7C4DFF, 0xFFD500F9, 0xFFFF4FA3, 0xFFC2185B, 0xFF795548, 0xFF3E2723,
).map { Color(it) }

/** Color → [tono 0..360, saturación 0..1, brillo 0..1]. */
private fun Color.toHsv(): FloatArray =
    FloatArray(3).also { android.graphics.Color.colorToHSV(toArgb(), it) }

/** Color → "#RRGGBB". */
private fun Color.toHex(): String = "#%06X".format(toArgb() and 0xFFFFFF)
