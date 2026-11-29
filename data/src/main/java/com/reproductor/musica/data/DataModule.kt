package com.reproductor.musica.data

import android.content.Context
import androidx.room.Room
import com.reproductor.musica.data.db.AppDatabase
import com.reproductor.musica.data.local.DsdDataSource
import com.reproductor.musica.data.local.MediaStoreDataSource
import kotlinx.coroutines.flow.first
import com.reproductor.musica.data.prefs.DataStoreSettingsRepository
import com.reproductor.musica.data.repository.MediaStoreMusicRepository
import com.reproductor.musica.data.repository.RoomPlaylistRepository
import com.reproductor.musica.domain.repository.MusicRepository
import com.reproductor.musica.domain.repository.PlaylistRepository
import com.reproductor.musica.domain.repository.SettingsRepository
import com.reproductor.musica.data.local.MediaStoreVideoDataSource
import com.reproductor.musica.data.repository.MediaStoreVideoRepository
import com.reproductor.musica.domain.repository.VideoRepository

/**
 * =====================================================================
 * DataModule — punto de entrada de la capa de datos (patrón FACTORY)
 * =====================================================================
 * Crea las implementaciones concretas y las entrega como INTERFACES del
 * dominio. Así :app nunca ve clases como Room o DataStore.
 *
 * TIP: para usar otra fuente de datos (ej. un servidor), creá otra
 * implementación de MusicRepository y devolvela aquí.
 */
class DataModule(context: Context) {

    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, "reproductor.db")
            // .addMigrations(MIGRATION_1_2)  ← agregar aquí al cambiar las tablas
            .build()
    }

    val musicRepository: MusicRepository by lazy {
        val dsd = DsdDataSource(appContext)
        MediaStoreMusicRepository(
            dataSource = MediaStoreDataSource(appContext, dsd),
            dsdSource = dsd,
            musicFolders = { settingsRepository.settings.first().musicFolders },
        )
    }

    /** Videos del teléfono (fix3). */
    val videoRepository: VideoRepository by lazy {
        MediaStoreVideoRepository(MediaStoreVideoDataSource(appContext))
    }

    val playlistRepository: PlaylistRepository by lazy {
        RoomPlaylistRepository(database.playlistDao())
    }

    val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(appContext)
    }
}
