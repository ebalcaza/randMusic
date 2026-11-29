# Guía de cambios (recetas)

Recetas cortas para los cambios más comunes. Primero leé la
[GUIA_DESARROLLADOR.md](GUIA_DESARROLLADOR.md) si es tu primera vez en el proyecto.

Antes de cambiar algo, preguntate **en qué capa va**:
- ¿Es una **regla** (qué debe pasar)? → `:domain` (caso de uso o modelo).
- ¿Es **de dónde salen/guardan los datos**? → `:data`.
- ¿Es **sonido / reproducción**? → `:player`.
- ¿Es **cómo se ve**? → `:app/ui`.

---

## Agregar un tema de color
1. `app/.../ui/theme/AppPalettes.kt`: copiá un `AppPalette`, cambiá `key`, `name` y colores.
2. Agregalo a `ALL`. Listo: aparece en la pantalla de Temas.

## Cambiar cómo se arma el tema personalizado
- Nombres de los 5 colores: `AppPalettes.CUSTOM_SLOTS`. Colores iniciales: `AppPalettes.CUSTOM_DEFAULTS`.
- Cómo se calculan los demás colores: `AppPalettes.custom()`.
- Colores rápidos del editor: `QUICK_COLORS` en `CustomThemeScreen.kt`.
- ⚠️ Si cambiás la **cantidad** de colores (5), también cambian `Settings.customColors` y el
  chequeo `size == 5` en `SettingsViewModel`.

## Agrupar algo en un recuadro de vidrio
```kotlin
GlassPanel(Modifier.fillMaxWidth(), title = "Mi sección") {
    // contenido: Text, Row, botones…
}
```
- Para que ocupe el espacio libre de una columna: `Modifier.weight(1f)`.
- Sin margen interno (listas): `contentPadding = PaddingValues(0.dp)`.
- Tiene que estar **dentro de un `GradientScreen`** para que funcione el desenfoque.

## Cambiar el fondo de mosaico
En `app/.../ui/components/Glass.kt`:
- Figuras: lista `MOSAIC_ICONS` (cualquier ícono de `Icons.Filled`).
- Qué tanto se notan: `alpha` en `rememberMusicMosaic` (0.06 oscuro / 0.08 claro).
- Tamaño de la grilla y de las figuras: `cellPx` (76.dp) e `iconPx` (30.dp).
- Otra distribución en una pantalla: `GradientScreen(mosaicSeed = otroNúmero)`.
- Cuánto desenfoca el vidrio: `.blur(18.dp)` en `GlassPanel`.

## Cambiar el límite del amplificador
`domain/.../model/Settings.kt` → `MAX_LOUDNESS_GAIN` (en milibeles: 1000 = +10 dB).
El aviso de distorsión está en `LoudnessPanel` (`EqualizerScreen.kt`, `value > 600f`).

## Agregar otro efecto de audio (ej. reverberación)
1. `domain/.../player/PlayerContracts.kt` → método nuevo en `AudioEffectsController`.
2. `player/.../effects/AndroidAudioEffects.kt` → crearlo en `attach()`, liberarlo en `release()`.
3. `Settings` + `SettingsRepository` + `DataStoreSettingsRepository` → guardar el valor.
4. `SyncAudioEffectsUseCase` → aplicarlo cuando cambian las preferencias.
5. `EqualizerViewModel` + `EqualizerScreen` → control en pantalla.

## Agregar un preset de ecualizador
`domain/.../model/Equalizer.kt` → `EqualizerPresets`: creá
`val MI_PRESET = EqualizerPreset("mi", "Mi ajuste", curve(60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz en dB))`
y sumalo a `ALL`.

## Agregar un visualizador (ej. círculo)
1. `domain/.../model/Settings.kt` → agregar `CIRCLE("Círculo")` a `VisualizerMode`.
2. `app/.../ui/components/visualizer/VisualizerRenderers.kt` → `object CircleRenderer : VisualizerRenderer`.
3. Registrarlo en `VisualizerRenderers.forMode`. El selector lo muestra solo.

## Agregar una forma de ver la música (ej. por año)
1. `domain/.../model/Music.kt` → campo nuevo en `Library` (ej. `years: List<YearGroup>`).
2. `domain/.../library/LibraryOrganizer.kt` → agrupar.
3. `app/.../ui/navigation/Routes.kt` → ruta nueva.
4. `app/.../ui/screens/library/LibraryScreens.kt` → pantalla (copiar `GenresScreen`).
5. `AppNavHost.kt` → `composable(Routes.YEARS) { ... }`.
6. `PlayerScreen.kt` → botón `NavTile` y campo en `PlayerNavigation`.

## Guardar una preferencia nueva
1. `domain/.../model/Settings.kt` → campo.
2. `domain/.../repository/Repositories.kt` → método `setX` en `SettingsRepository`.
3. `data/.../prefs/DataStoreSettingsRepository.kt` → `Key`, lectura y escritura.

## Cambiar la base de datos (ej. reordenar canciones en listas)
1. Agregar la consulta en `data/.../db/AppDatabase.kt` (`PlaylistDao`).
2. Si cambian tablas/columnas: subir `version` y escribir `Migration` en `DataModule.kt`.
3. Exponerlo en `PlaylistRepository` (dominio) → `RoomPlaylistRepository` → caso de uso → ViewModel.

## Cambiar los segundos de adelantar/retroceder
`PlayerViewModel.SEEK_STEP_MS`.

## Videos (fix3)
- Segundos del doble toque y de los botones ±10: `VideoViewModel.SEEK_STEP_MS`.
- Velocidades disponibles: `VideoPlaybackState.SPEEDS` (dominio).
- Tiempo hasta que se ocultan los controles: `CONTROLS_TIMEOUT_MS` en `VideoPlayerScreen.kt`.
- Orden dentro de una carpeta: `VideoOrganizer.organize`.
- Ocultar videos cortos: agregar condición de `DURATION` en `MediaStoreVideoDataSource`.
- Subtítulos / pista de audio: en `ExoVideoPlayer` usar `trackSelectionParameters`; exponer la
  opción en el contrato `VideoPlayer` y en el `VideoViewModel`.
- Mensajes de error: `ExoVideoPlayer.onPlayerError`.

## Cambiar la duración mínima de las canciones
`MediaStoreDataSource.MIN_DURATION_MS`.

## Botones extra en la notificación / pantalla de bloqueo
`PlaybackService.lockScreenButtons()` (hoy: Aleatorio y Repetir). Agregar el `CommandButton`,
su constante `CMD_...` en `CUSTOM_COMMANDS` y manejarlo en `onCustomCommand`.
Android 13+ muestra como máximo 2 botones propios.

## Cambiar el texto de la pantalla de bloqueo
`Media3MusicPlayer.lockScreenSubtitle()` ("Artista · Álbum · Año"). El artista original viaja
en `MediaMetadata.extras` (`EXTRA_ARTIST`) y es el que muestra la app.
Portada por defecto: `player/src/main/res/drawable/player_default_artwork.xml`.
Ícono de la barra: `player/src/main/res/drawable/ic_stat_randmusic.xml`.

## Cambiar el motor de reproducción
Solo se reescribe `:player` implementando `MusicPlayer` / `AudioEffectsController`. La UI y el dominio no cambian.

## Reemplazar la inyección manual por Hilt
Solo cambian `AppContainer` y `AppViewModelProvider`. Los ViewModels ya reciben todo por constructor.


## Publicar una versión nueva
1. `app/build.gradle.kts` → `versionCode` +1 y `versionName` (ej. "1.2").
2. `scripts\compilar-apk.ps1` (tests + APK firmado + copia a `instalador\` y `web\descargas\`).
3. Firmar **SIEMPRE con la misma llave** (`reproductor-release.jks`).
4. Subir el APK para que se descargue desde el sitio: ver [PUBLICAR_APK.md](PUBLICAR_APK.md).
5. Anotar el cambio en el HISTORIAL de `claude.txt` y, si es visible, en `web/index.html`.
