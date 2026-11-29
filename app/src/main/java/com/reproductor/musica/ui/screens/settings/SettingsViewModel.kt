package com.reproductor.musica.ui.screens.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reproductor.musica.domain.model.Settings
import com.reproductor.musica.domain.repository.SettingsRepository
import com.reproductor.musica.ui.theme.AppPalette
import com.reproductor.musica.ui.theme.AppPalettes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * =====================================================================
 * SettingsViewModel — tema de colores
 * =====================================================================
 * Lo usa MainActivity (para pintar toda la app con el tema elegido)
 * y las pantallas de Temas y de Tema personalizado (para cambiarlo).
 */
class SettingsViewModel(private val settings: SettingsRepository) : ViewModel() {

    /** Clave del tema actual. Empieza en el oscuro (predeterminado). */
    val themeKey: StateFlow<String> = settings.settings.map { it.themeKey }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings.DEFAULT_THEME)

    /** Los 5 colores del tema personalizado (o los predeterminados si nunca se eligieron). */
    val customColors: StateFlow<List<Color>> = settings.settings
        .map { s -> s.customColors.takeIf { it.size == 5 }?.map { Color(it.toInt()) } ?: AppPalettes.CUSTOM_DEFAULTS }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPalettes.CUSTOM_DEFAULTS)

    /** Paleta completa a aplicar en toda la app. */
    val palette: StateFlow<AppPalette> = settings.settings
        .map { s ->
            val custom = s.customColors.takeIf { it.size == 5 }?.map { Color(it.toInt()) }
                ?: AppPalettes.CUSTOM_DEFAULTS
            AppPalettes.resolve(s.themeKey, custom)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPalettes.DARK)

    /** Modo aleatorio del tema personalizado (colores nuevos en cada inicio). */
    val randomColorsOnStart: StateFlow<Boolean> = settings.settings.map { it.randomColorsOnStart }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        // MODO ALEATORIO: este ViewModel se crea una vez cada vez que se abre
        // la app. Si el modo está activo, se generan y aplican 5 colores nuevos.
        viewModelScope.launch {
            if (settings.settings.first().randomColorsOnStart) {
                onCustomThemeSaved(AppPalettes.randomCustomColors())
            }
        }
    }

    fun onThemeSelected(key: String) = viewModelScope.launch { settings.setTheme(key) }

    /** Enciende/apaga el modo aleatorio (los colores del momento los aplica el editor). */
    fun onRandomColorsOnStartChange(enabled: Boolean) = viewModelScope.launch {
        settings.setRandomColorsOnStart(enabled)
    }

    /** Guarda los 5 colores y activa el tema personalizado. */
    fun onCustomThemeSaved(colors: List<Color>) = viewModelScope.launch {
        settings.setCustomTheme(colors.map { it.toArgb().toLong() and 0xFFFFFFFFL })
    }
}
