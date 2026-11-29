package com.reproductor.musica.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.ui.theme.LocalPalette

/**
 * =====================================================================
 * Componentes comunes reutilizados por todas las pantallas
 * =====================================================================
 * TIP: si cambiás algo aquí (ej. el alto de la barra superior), cambia
 * en TODAS las pantallas a la vez. Ese es el objetivo.
 */

/**
 * Fondo de todas las pantallas: degradé del tema + mosaico de figuras
 * musicales suaves (ver Glass.kt). Los GlassPanel de adentro lo usan
 * para el efecto vidrio.
 *
 * @param mosaicSeed cambia la distribución de figuras: cada pantalla
 *                   usa uno distinto para que no se vean todas iguales.
 */
@Composable
fun GradientScreen(mosaicSeed: Int = 0, content: @Composable ColumnScope.() -> Unit) {
    val mosaic = rememberMusicMosaic(mosaicSeed)
    CompositionLocalProvider(LocalMosaic provides mosaic) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned {
                    mosaic.screenSize = it.size.toSize()
                    mosaic.screenOrigin = it.positionInWindow()
                }
                .drawBehind { with(mosaic) { drawBackground(Offset.Zero) } }
                .statusBarsPadding(),
            content = content,
        )
    }
}

/** Barra superior: botón "atrás" opcional, título y acciones a la derecha. */
@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val palette = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = palette.text)
            }
        } else {
            Box(Modifier.size(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title, color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(subtitle, color = palette.textSecondary, fontSize = 13.sp, maxLines = 1)
            }
        }
        actions()
    }
}

/**
 * Color de fondo ALTERNADO para las filas de cualquier lista
 * (requisito: "todas las listas deberán alternar su color de fondo").
 */
@Composable
fun alternatingRowColor(index: Int): Color {
    val p = LocalPalette.current
    // Translúcidas: dejan ver el recuadro de vidrio y el mosaico de fondo.
    return if (index % 2 == 0) p.rowEven.copy(alpha = 0.30f) else p.rowOdd.copy(alpha = 0.62f)
}

/** Mensaje centrado cuando una lista está vacía. */
@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Default.LibraryMusic, null, tint = palette.textSecondary, modifier = Modifier.size(56.dp))
        Text(
            message, color = palette.textSecondary, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

/** Convierte milisegundos a "m:ss" (o "h:mm:ss" si dura más de una hora). */
fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
