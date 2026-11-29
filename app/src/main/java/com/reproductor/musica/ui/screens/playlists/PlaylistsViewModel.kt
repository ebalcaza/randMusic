package com.reproductor.musica.ui.screens.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reproductor.musica.domain.model.PlaylistWithSongs
import com.reproductor.musica.domain.usecase.PlaylistUseCases
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * =====================================================================
 * PlaylistsViewModel — listas creadas por el usuario
 * =====================================================================
 * Crear (con nombre), renombrar, borrar, agregar y quitar canciones.
 * Todas las operaciones pasan por los casos de uso del dominio.
 */
class PlaylistsViewModel(private val useCases: PlaylistUseCases) : ViewModel() {

    /**
     * Todas las listas con sus canciones. Se actualiza sola cuando cambia la
     * base de datos (Room avisa). WhileSubscribed(5_000): si nadie la mira
     * por 5 segundos deja de escuchar (ahorra batería); al girar la pantalla
     * no se corta porque vuelve antes de los 5 s.
     */
    val playlists: StateFlow<List<PlaylistWithSongs>> = useCases.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Crea una lista; si se pasan canciones, las agrega de una vez
     * (usado por "Agregar a lista → Nueva lista").
     */
    fun create(name: String, songIds: List<Long> = emptyList()) = viewModelScope.launch {
        val id = useCases.create(name)
        if (songIds.isNotEmpty()) useCases.addSongs(id, songIds)
    }

    // Operaciones simples: cada una llama a su caso de uso en segundo plano.
    fun rename(id: Long, name: String) = viewModelScope.launch { useCases.rename(id, name) }
    fun delete(id: Long) = viewModelScope.launch { useCases.delete(id) }
    fun addSongs(playlistId: Long, songIds: List<Long>) = viewModelScope.launch { useCases.addSongs(playlistId, songIds) }
    fun removeSong(playlistId: Long, songId: Long) = viewModelScope.launch { useCases.removeSong(playlistId, songId) }
}
