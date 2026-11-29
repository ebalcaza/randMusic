package com.reproductor.musica.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.domain.model.Settings
import com.reproductor.musica.ui.components.AppTopBar
import com.reproductor.musica.ui.components.GradientScreen
import com.reproductor.musica.ui.theme.AppPalette
import com.reproductor.musica.ui.theme.AppPalettes
import com.reproductor.musica.ui.theme.LocalPalette

/**
 * =====================================================================
 * ThemesScreen — elegir el modelo de color de la interfaz
 * =====================================================================
 * Muestra una tarjeta por tema con su degradé y sus colores.
 * Los temas fijos se definen en ui/theme/AppPalettes.kt.
 * La última tarjeta es "Personalizado": abre el editor de 5 colores
 * ([CustomThemeScreen]).
 *
 * @param customPalette tema personalizado con los colores guardados.
 */
@Composable
fun ThemesScreen(
    selectedKey: String,
    customPalette: AppPalette,
    onSelect: (String) -> Unit,
    onEditCustom: () -> Unit,
    onBack: () -> Unit,
) {
    GradientScreen(mosaicSeed = 3) {
        AppTopBar(title = "Temas de color", onBack = onBack)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(AppPalettes.ALL, key = { it.key }) { palette ->
                ThemeCard(palette, palette.key == selectedKey) { onSelect(palette.key) }
            }
            // Tema personalizado: ocupa las 2 columnas.
            item(key = Settings.CUSTOM_THEME, span = { GridItemSpan(maxLineSpan) }) {
                CustomThemeCard(
                    palette = customPalette,
                    selected = selectedKey == Settings.CUSTOM_THEME,
                    onEdit = onEditCustom,
                )
            }
        }
    }
}

/** Tarjeta de vista previa de un tema (pintada con SUS colores, no los actuales). */
@Composable
fun ThemeCard(p: AppPalette, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val current = LocalPalette.current
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(p.backgroundGradient))
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) current.primary else current.textSecondary.copy(alpha = 0.3f),
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.name, color = p.text, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (selected) Icon(Icons.Default.CheckCircle, "Seleccionado", tint = p.primary)
        }
        ThemePreview(p)
    }
}

/** Mini visualizador + filas alternadas + muestras de color de un tema. */
@Composable
private fun ThemePreview(p: AppPalette) {
    // Mini "visualizador" con el degradé del tema.
    Box(
        Modifier
            .padding(vertical = 10.dp)
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Brush.horizontalGradient(p.visualizerGradient))
    )
    // Filas alternadas de ejemplo.
    listOf(p.rowEven, p.rowOdd, p.rowEven).forEach {
        Box(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .background(it)
        )
    }
    // Muestras de color: principal, complementario, texto, secundario, superficie.
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(p.primary, p.complementary, p.text, p.textSecondary, p.surface).forEach {
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(it)
                    .border(1.dp, p.textSecondary.copy(alpha = 0.4f), CircleShape)
            )
        }
    }
}

/** Tarjeta ancha del tema personalizado: al tocarla se abre el editor. */
@Composable
private fun CustomThemeCard(palette: AppPalette, selected: Boolean, onEdit: () -> Unit) {
    val current = LocalPalette.current
    Column(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(palette.backgroundGradient))
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) current.primary else current.textSecondary.copy(alpha = 0.3f),
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onEdit)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Personalizado", color = palette.text, fontWeight = FontWeight.Bold)
                Text(
                    "Elegí tus propios 5 colores", color = palette.textSecondary, fontSize = 13.sp,
                )
            }
            if (selected) Icon(Icons.Default.CheckCircle, "Seleccionado", tint = palette.primary)
            Box(
                Modifier
                    .padding(start = 8.dp)
                    .clip(CircleShape)
                    .background(palette.primary)
                    .padding(8.dp)
            ) {
                Icon(Icons.Default.Edit, "Editar colores", tint = palette.onPrimary, modifier = Modifier.size(18.dp))
            }
        }
        // Los 5 colores elegidos, en grande.
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(palette.background, palette.surface, palette.primary, palette.complementary, palette.text)
                .forEach {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(it)
                            .border(1.dp, palette.textSecondary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    )
                }
        }
    }
}
