package com.reproductor.musica.data.repository

import com.reproductor.musica.data.local.MediaStoreVideoDataSource
import com.reproductor.musica.domain.library.VideoOrganizer
import com.reproductor.musica.domain.model.VideoLibrary
import com.reproductor.musica.domain.repository.VideoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * =====================================================================
 * MediaStoreVideoRepository — implementación de [VideoRepository] (fix3)
 * =====================================================================
 * Lee con [MediaStoreVideoDataSource] y organiza con [VideoOrganizer].
 * Sin permiso de videos → biblioteca vacía (no se cae la app).
 */
class MediaStoreVideoRepository(
    private val dataSource: MediaStoreVideoDataSource,
) : VideoRepository {

    private val _videos = MutableStateFlow(VideoLibrary())
    override val videos: StateFlow<VideoLibrary> = _videos.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    override val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    /** Evita dos escaneos simultáneos. */
    private val mutex = Mutex()

    override suspend fun refresh() = mutex.withLock {
        withContext(Dispatchers.IO) {
            _isLoading.value = true
            try {
                _videos.value = VideoOrganizer.organize(dataSource.loadVideos())
            } catch (e: SecurityException) {
                _videos.value = VideoLibrary()
            } finally {
                _isLoading.value = false
            }
        }
    }
}
