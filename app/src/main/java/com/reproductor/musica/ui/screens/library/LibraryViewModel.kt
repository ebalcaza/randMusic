package com.reproductor.musica.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reproductor.musica.domain.model.Library
import com.reproductor.musica.domain.usecase.MusicFolderUseCases
import com.reproductor.musica.domain.usecase.ObserveLibraryUseCase
import com.reproductor.musica.domain.usecase.RefreshLibraryUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * =====================================================================
 * LibraryViewModel — biblioteca musical (canciones, álbumes, artistas, géneros)
 * =====================================================================
 * Compartido por todas las pantallas de biblioteca (se crea en AppNavHost).
 * Escanear la memoria lleva unos segundos con muchas canciones: se hace en
 * segundo plano (viewModelScope.launch) para no congelar la pantalla.
 *
 * También maneja las "carpetas de música" (donde se buscan archivos DSD).
 */
class LibraryViewModel(
    observeLibrary: ObserveLibraryUseCase,
    private val refreshLibrary: RefreshLibraryUseCase,
    private val folders: MusicFolderUseCases,
) : ViewModel() {

    /** Toda la música ya organizada: canciones A-Z, álbumes, artistas y géneros. */
    val library: StateFlow<Library> = observeLibrary()

    /** true mientras se escanea la memoria (se muestra un indicador de carga). */
    val isLoading: StateFlow<Boolean> = observeLibrary.isLoading()

    /** Carpetas elegidas por el usuario (URIs). */
    val musicFolders: StateFlow<List<String>> = folders.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Vuelve a leer la memoria (al abrir la app o al conceder el permiso). */
    fun refresh() {
        viewModelScope.launch { refreshLibrary() }
    }

    fun addFolder(uri: String) {
        viewModelScope.launch { folders.add(uri) }
    }

    fun removeFolder(uri: String) {
        viewModelScope.launch { folders.remove(uri) }
    }
}
