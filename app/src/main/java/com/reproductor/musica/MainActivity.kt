package com.reproductor.musica

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reproductor.musica.ui.AppViewModelProvider
import com.reproductor.musica.ui.navigation.AppNavHost
import com.reproductor.musica.ui.screens.library.LibraryViewModel
import com.reproductor.musica.ui.screens.settings.SettingsViewModel
import com.reproductor.musica.ui.theme.MusicTheme

/**
 * =====================================================================
 * MainActivity — única pantalla de Android de la app
 * =====================================================================
 * Responsabilidades (solo estas):
 *  1. Pedir los permisos necesarios.
 *  2. Aplicar el tema de colores elegido.
 *  3. Mostrar la navegación (AppNavHost), que contiene todas las pantallas.
 *
 * Permisos:
 *  - Leer audio (obligatorio para ver la música) y videos (fix3).
 *  - Notificaciones (Android 13+, para los controles en la notificación).
 *  - RECORD_AUDIO (opcional: solo para que ondas/barras sigan la música).
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }

    override fun onResume() {
        super.onResume()
        // Por si se cambió el volumen desde otra app mientras estábamos afuera.
        (application as MusicApp).container.volumeController.refresh()
    }

    @Composable
    private fun App() {
        val settingsVm: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
        val libraryVm: LibraryViewModel = viewModel(factory = AppViewModelProvider.Factory)
        val palette by settingsVm.palette.collectAsStateWithLifecycle()

        // Barras del sistema (hora, batería) del color del tema.
        LaunchedEffect(palette) {
            val bar = palette.background.toArgb()
            val style = if (palette.isDark) SystemBarStyle.dark(bar) else SystemBarStyle.light(bar, bar)
            enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        }

        var canVisualize by remember { mutableStateOf(isGranted(Manifest.permission.RECORD_AUDIO)) }

        // Pedido de permisos al iniciar.
        val launcher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {
            canVisualize = isGranted(Manifest.permission.RECORD_AUDIO)
            libraryVm.refresh() // con permiso de lectura ya se puede escanear
        }
        LaunchedEffect(Unit) {
            val needed = startupPermissions().filterNot(::isGranted)
            if (needed.isEmpty()) libraryVm.refresh() else launcher.launch(needed.toTypedArray())
        }

        val visualizerLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted -> canVisualize = granted }

        MusicTheme(palette) {
            AppNavHost(
                settingsVm = settingsVm,
                canVisualize = canVisualize,
                onRequestVisualizerPermission = { visualizerLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            )
        }
    }

    /** Permisos que se piden al abrir la app, según la versión de Android. */
    private fun startupPermissions(): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.READ_MEDIA_AUDIO)
            add(Manifest.permission.READ_MEDIA_VIDEO) // fix3: videos (en Android 12- lo cubre READ_EXTERNAL_STORAGE)
            add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        add(Manifest.permission.RECORD_AUDIO)
    }

    private fun isGranted(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
}
