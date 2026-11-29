package com.reproductor.musica.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush

/**
 * Paleta actual, accesible desde cualquier pantalla con `LocalPalette.current`
 * (patrón "CompositionLocal" de Compose: evita pasar la paleta por parámetro
 * a cada función).
 */
val LocalPalette = staticCompositionLocalOf { AppPalettes.DARK }

/**
 * Tema de la app. Envuelve toda la interfaz (ver MainActivity).
 * Además de exponer la paleta, la traduce al esquema de Material 3 para
 * que botones, sliders, diálogos, etc. tomen los colores automáticamente.
 */
@Composable
fun MusicTheme(palette: AppPalette, content: @Composable () -> Unit) {
    // Transición suave del color principal al cambiar de tema.
    val primary = animateColorAsState(palette.primary, tween(400), label = "primary").value

    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = primary, onPrimary = palette.onPrimary,
            secondary = palette.complementary, tertiary = palette.complementary,
            background = palette.background, onBackground = palette.text,
            surface = palette.surface, onSurface = palette.text,
            surfaceVariant = palette.rowOdd, onSurfaceVariant = palette.textSecondary,
            surfaceContainerHigh = palette.surface, surfaceContainer = palette.surface,
        )
    } else {
        lightColorScheme(
            primary = primary, onPrimary = palette.onPrimary,
            secondary = palette.complementary, tertiary = palette.complementary,
            background = palette.background, onBackground = palette.text,
            surface = palette.surface, onSurface = palette.text,
            surfaceVariant = palette.rowOdd, onSurfaceVariant = palette.textSecondary,
            surfaceContainerHigh = palette.surface, surfaceContainer = palette.surface,
        )
    }

    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/** Degradé vertical de fondo del tema actual. */
val AppPalette.backgroundBrush: Brush get() = Brush.verticalGradient(backgroundGradient)

/** Degradé horizontal principal → complementario (botones destacados, encabezados). */
val AppPalette.accentBrush: Brush get() = Brush.linearGradient(listOf(primary, complementary))
