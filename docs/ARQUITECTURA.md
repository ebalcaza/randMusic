# Arquitectura de RandMusic

> ¿Recién llegás al proyecto? Empezá por [GUIA_DESARROLLADOR.md](GUIA_DESARROLLADOR.md)
> y volvé acá cuando quieras entender **por qué** el código está organizado así.

## Resumen en una frase

**Clean Architecture** en 4 módulos de Gradle + **MVVM** en la interfaz: las reglas del
reproductor viven en un módulo de Kotlin puro (`:domain`) que no sabe nada de Android, y
todo lo demás (pantallas, base de datos, audio) se "enchufa" alrededor.

```
            ┌──────────────────────────────┐
            │            :app              │  Interfaz (Jetpack Compose) + ViewModels
            │  ui/ · di/AppContainer       │  + armado de dependencias
            └──────┬───────────┬───────────┘
                   │           │
         ┌─────────▼──┐   ┌────▼──────────────┐
         │   :data    │   │      :player      │   Implementaciones con
         │ MediaStore │   │ ExoPlayer (Media3)│   tecnologías de Android
         │ Room       │   │ Equalizer/BassBoost│
         │ DataStore  │   │ LoudnessEnhancer  │
         │            │   │ Visualizer        │
         └─────────┬──┘   └────┬──────────────┘
                   │           │
            ┌──────▼───────────▼───────────┐
            │           :domain            │  Kotlin PURO: modelos,
            │ model/ repository/ player/   │  contratos (interfaces),
            │ usecase/ library/ audio/     │  casos de uso (reglas)
            └──────────────────────────────┘
```

**Regla de oro:** las flechas solo apuntan hacia abajo. `:domain` no conoce a nadie.

¿Por qué conviene?
- Se puede cambiar Room, ExoPlayer o la interfaz **sin tocar las reglas**.
- El dominio se prueba en la PC en segundos, sin teléfono (`gradlew :domain:test`).
- Cada cosa tiene un lugar obvio: si buscás "cómo se ordenan las canciones", está en el
  dominio; si buscás "de qué color es el botón", está en `:app/ui`.

## Cómo se comunican las capas

```
   PANTALLA (Composable)          ← dibuja un estado, avisa acciones
        │  ▲
 acción │  │ estado (StateFlow)
        ▼  │
   VIEWMODEL                      ← traduce acciones a casos de uso
        │  ▲
        ▼  │
   CASO DE USO (dominio)          ← aplica la regla de negocio
        │  ▲
        ▼  │
   INTERFAZ del dominio           ← MusicRepository, MusicPlayer, ...
        │  ▲
        ▼  │
   IMPLEMENTACIÓN (:data/:player) ← habla con Android
```

- Hacia **abajo** viajan **acciones** ("reproducí esto", "guardá este tema").
- Hacia **arriba** viajan **datos observables** (`Flow` / `StateFlow`): cuando algo cambia
  abajo, la pantalla se redibuja sola. Nadie "pregunta" el estado a cada rato.

## Módulos

### `:domain` (Kotlin puro, sin Android)
| Paquete | Contenido |
|---|---|
| `model/` | `Song`, `Album`, `Artist`, `Genre`, `Playlist`, `PlaylistWithSongs`, `Library`, `PlaybackState`, `RepeatMode`, `Settings` (incluye tema personalizado y amplificador), `VisualizerMode`, `EqualizerPreset(s)`, `EqualizerCapabilities`, `VisualizerFrame`, `VolumeState` |
| `repository/` | Interfaces `MusicRepository`, `PlaylistRepository`, `SettingsRepository` |
| `player/` | Interfaces `MusicPlayer`, `AudioEffectsController`, `VolumeController` |
| `usecase/` | Casos de uso: biblioteca, listas, reproducción, ecualizador/amplificador |
| `library/LibraryOrganizer` | Orden alfabético (español, ignora acentos) y agrupaciones |
| `audio/SpectrumAnalyzer` | Convierte datos crudos de audio en ondas y barras |
| `donation/Cbu` | Reglas del CBU/CVU: validar dígitos verificadores, separar en partes, formatear |
| `model/Video.kt` (fix3) | `Video`, `VideoFolder`, `VideoLibrary`, `VideoPlaybackState` |
| `library/VideoOrganizer` (fix3) | Videos A-Z y por carpeta (más nuevos primero); ciclo de velocidades |
| `usecase/VideoUseCases` (fix3) | Observar/refrescar videos, reproducir (pausa la música), play/pausa, velocidad. Contratos: `VideoRepository`, `VideoPlayer` |

### `:data` (de dónde salen y dónde se guardan los datos)
| Clase | Implementa |
|---|---|
| `local/MediaStoreDataSource` | Lee canciones de MediaStore (Cursor → `Song`) |
| `repository/MediaStoreMusicRepository` | `MusicRepository` |
| `repository/RoomPlaylistRepository` + `db/AppDatabase` | `PlaylistRepository` |
| `prefs/DataStoreSettingsRepository` | `SettingsRepository` (tema, colores propios, ecualizador, amplificador…) |
| `local/MediaStoreVideoDataSource` + `repository/MediaStoreVideoRepository` (fix3) | `VideoRepository` (tabla de videos de MediaStore) |
| `DataModule` | Fábrica que entrega todo como interfaces |

### `:player` (sonido)
| Clase | Implementa |
|---|---|
| `service/PlaybackService` | Servicio Media3 con ExoPlayer + MediaSession (notificación, segundo plano, botones Aleatorio/Repetir del bloqueo) |
| `service/FallbackArtworkLoader` | Portada del bloqueo/notificación con respaldo (CD de RandMusic si no hay) |
| `controller/Media3MusicPlayer` | `MusicPlayer` (habla con el servicio por `MediaController`) |
| `effects/AndroidAudioEffects` | `AudioEffectsController` (Equalizer, BassBoost, LoudnessEnhancer, Visualizer) |
| `volume/AndroidVolumeController` | `VolumeController` (volumen de música del sistema) |
| `video/ExoVideoPlayer` (fix3) | `VideoPlayer` + `VideoSurfaceBinder`: un ExoPlayer propio para video (no usa el servicio); se crea al reproducir y se libera al salir |
| `PlayerModule` | Singleton/fábrica compartida por la UI y el servicio |

### `:app` (lo que se ve)
| Paquete | Contenido |
|---|---|
| `MusicApp`, `MainActivity` | Arranque, permisos, tema |
| `di/AppContainer` | Raíz de composición: crea casos de uso y conecta capas |
| `ui/AppViewModelProvider` | Fábrica de ViewModels |
| `ui/navigation/` | `Routes` (direcciones de pantallas) y `AppNavHost` (mapa de navegación) |
| `ui/theme/` | `AppPalettes` (7 temas + personalizado) y `Theme` (`MusicTheme`, `LocalPalette`) |
| `ui/components/` | Piezas reutilizables: `Common` (fondo, barra superior), `Glass` (mosaico + recuadros de vidrio), `SongRow`, `AlbumArt`, `MiniPlayer`, `Dialogs`, `visualizer/` |
| `ui/screens/<función>/` | Pantalla + ViewModel de cada función: `player`, `library`, `playlists`, `equalizer`, `settings`, `donate` (Colaborar; datos editables en `DonationInfo.kt`), `video` (fix3: `VideosScreen`, `VideoFolderScreen`, `VideoPlayerScreen`, `VideoViewModel`) |

### Fuera del código Android
| Carpeta | Contenido |
|---|---|
| `web/` | Sitio de presentación (HTML/CSS/JS), ver [SITIO_WEB.md](SITIO_WEB.md) |
| `scripts/` | `compilar-apk.ps1`, `crear-keystore.ps1` |
| `instalador/` | APK generados |
| `.github/workflows/` | Publicación automática del sitio en GitHub Pages |

## Patrones de diseño usados

| Patrón | Dónde | Para qué |
|---|---|---|
| **Clean Architecture / Inversión de dependencias** | módulos | El dominio define interfaces; data/player las implementan |
| **Repository** | `domain/repository`, `data/repository` | Ocultar de dónde salen los datos |
| **Use Case / Interactor** | `domain/usecase` | Una regla de negocio por clase |
| **Facade** | `PlaylistUseCases`, `Media3MusicPlayer` | Simplificar APIs complejas |
| **Proxy (perezoso)** | `Media3MusicPlayer.withController` | Encola acciones hasta conectar con el servicio |
| **Adapter / Mapper** | `MediaStoreDataSource`, `RoomPlaylistRepository`, `AndroidAudioEffects`, `DataStoreSettingsRepository` | Traducir tipos de Android ↔ modelos del dominio |
| **Strategy** | `EqualizerPreset`, `VisualizerRenderer` (Wave/Bars) | Algoritmos intercambiables |
| **State** | `RepeatMode.next()` | Cada modo sabe cuál sigue |
| **Command** | `PlaybackService.CMD_RESHUFFLE` | Pedido propio al servicio de reproducción |
| **Observer** | `StateFlow`/`Flow` en todo el proyecto, `ContentObserver` de volumen | La UI se actualiza sola |
| **Factory** | `DataModule`, `PlayerModule`, `AppViewModelProvider`, `AppPalettes.custom()` | Construir objetos con sus dependencias |
| **Singleton** | `PlayerModule.get()` | Compartir efectos de audio entre UI y servicio |
| **Registry** | `AppPalettes`, `EqualizerPresets`, `VisualizerRenderers` | Catálogos buscables por clave |
| **Mediator** | `AppNavHost` | Las pantallas no se conocen entre sí |
| **MVVM + UDF** | `ui/screens/*` | Estado inmutable hacia abajo, acciones hacia arriba |
| **Composition Root / DI manual** | `AppContainer` | Único lugar con clases concretas |
| **CompositionLocal** (Compose) | `LocalPalette`, `LocalMosaic` | Dar el tema y el mosaico a toda la pantalla sin pasarlos por parámetro |

---

## Flujos importantes (paso a paso)

### 1. Arranque de la app
1. Android crea `MusicApp` → crea `AppContainer` y llama `start()`.
2. `start()` lanza `SyncAudioEffectsUseCase`, que queda escuchando las preferencias.
3. `MainActivity` pide permisos, lee la paleta (`SettingsViewModel.palette`) y dibuja
   `MusicTheme { AppNavHost(...) }`.
4. Con el permiso de lectura concedido, `LibraryViewModel.refresh()` escanea la música.

### 2. Tocar "Aleatorio" en un álbum
1. `AlbumDetailScreen` → `onPlay(null, true)`.
2. `AppNavHost` → `PlayerViewModel.play(songs, null, true)`.
3. `PlaySongsUseCase` (dominio): elige inicio al azar, `setQueue`, `setShuffleEnabled(true)`, `reshuffle()`.
4. `Media3MusicPlayer` envía los comandos al servicio por `MediaController`.
5. `PlaybackService` recibe `CMD_RESHUFFLE` y crea un `DefaultShuffleOrder` nuevo (semilla = reloj).
6. ExoPlayer cambia de estado → `Player.Listener` → `PlaybackState` → la UI se redibuja.

### 3. Ecualizador y amplificador (fuente única de verdad)
```
EqualizerScreen ──guarda──► SettingsRepository (DataStore)
                                     │
                        SyncAudioEffectsUseCase (observa)
                                     │ aplica
                                     ▼
          AndroidAudioEffects (Equalizer, BassBoost, LoudnessEnhancer reales)
```
La pantalla nunca toca el hardware: así lo que se ve siempre coincide con lo que suena,
y las preferencias se re-aplican solas cuando el servicio de audio se recrea.
El amplificador se aplica aunque el interruptor del ecualizador esté apagado.

### 4. Cambiar el tema de colores
```
ThemesScreen / CustomThemeScreen
      │ onThemeSelected(key) / onCustomThemeSaved(5 colores)
      ▼
SettingsViewModel ──► SettingsRepository (DataStore: "theme", "custom_colors")
      ▲                         │
      └──── palette (StateFlow) ◄┘   AppPalettes.resolve(key, colores)
      │
MainActivity → MusicTheme(palette) → toda la app se repinta
```
El tema personalizado guarda solo 5 colores (Fondo, Paneles, Principal, Acento, Texto);
`AppPalettes.custom()` calcula el resto (filas alternadas, degradés, texto secundario y
el color del texto sobre el botón principal).

### 5. Cómo se dibuja una pantalla (fondo + recuadros de vidrio)
```
GradientScreen(mosaicSeed)            ← degradé del tema + mosaico de figuras musicales
 ├─ AppTopBar                         ← título y botones
 └─ GlassPanel(...)                   ← recuadro translúcido con borde
     ├─ (Android 12+) capa borrosa:   vuelve a dibujar el fondo que tiene detrás y lo desenfoca
     ├─ capa translúcida del color "Paneles"
     └─ contenido (botones, listas…)
```
`GradientScreen` publica el mosaico en `LocalMosaic`; cada `GlassPanel` sabe su posición en
la pantalla y dibuja justo el pedazo de fondo que le queda detrás. En Android 11 o anterior
no existe el desenfoque, así que el recuadro queda solo translúcido.

### 6. Escaneo de la biblioteca
`LibraryViewModel.refresh()` → `RefreshLibraryUseCase` → `MusicRepository.refresh()` →
`MediaStoreDataSource` consulta MediaStore → lista de `Song` → `LibraryOrganizer` arma
álbumes, artistas y géneros → `Library` (StateFlow) → las pantallas de biblioteca se redibujan.

### 7. Ver un video (fix3)
Tocar un video → `VideoViewModel.play(lista, i)` → `PlayVideosUseCase`: si la música suena,
`MusicPlayer.pause()`; luego `VideoPlayer.setQueue()` → `ExoVideoPlayer` crea su ExoPlayer →
se navega a `VideoPlayerScreen`, cuya `SurfaceView` se conecta con `VideoSurfaceBinder` →
la imagen aparece; `VideoPlaybackState` (StateFlow) mueve barra y botones. Al salir de la
pantalla, `onDispose` restaura orientación y barras y llama `VideoPlayer.release()`.

## Decisiones no obvias (y por qué)

| Decisión | Motivo |
|---|---|
| Aleatorio con comando propio `CMD_RESHUFFLE` | `shuffleModeEnabled` de ExoPlayer no vuelve a mezclar al reactivarlo |
| La uri viaja en `RequestMetadata.mediaUri` | Los `MediaItem` enviados por `MediaController` pierden la uri local |
| `PlayerModule` es singleton | El servicio (creado por Android) y la UI deben compartir los efectos de audio |
| Volumen = volumen del sistema | Así coincide con los botones físicos; para ir más allá está el amplificador |
| Visualizer pide RECORD_AUDIO | Lo exige Android para leer el audio de salida; no se graba el micrófono |
| Géneros en Android < 11 | La columna GENRE no existe; se recorre `Genres.Members` |
| Número de pista `% 1000` | MediaStore guarda disco×1000 + pista |
| Desenfoque solo en Android 12+ | `Modifier.blur` usa `RenderEffect`, que no existe antes |
| En la sesión, `artist` = "Artista · Álbum · Año" | Android 13+ solo muestra título y artista en el bloqueo; el artista real viaja en `extras` y es el que lee la app |
| Aleatorio/Repetir del bloqueo se resuelven en `PlaybackService` | Android manda esos botones directo al servicio (la app puede estar cerrada); se repite la regla "al activar, mezclar de nuevo" y se reusa `RepeatMode.next()` |
| Video con ExoPlayer propio, fuera de `PlaybackService` | El video necesita una superficie en pantalla y se libera al salir; así la cola de música no se toca |
| `VideoSurfaceBinder` llega a la UI (excepción a "solo interfaces del dominio") | Una `SurfaceView` es de Android por naturaleza; el dominio no puede conocerla. Se expone solo esa interfaz mínima desde `AppContainer` |
| `configChanges` en la Activity | Al girar para ver un video no se recrea la Activity (sin cortes); Compose se adapta al nuevo tamaño |
| Sin radio FM/AM | Android no expone el sintonizador a apps comunes; el usuario decidió no agregar radio |
| applicationId `com.reproductor.musica` (no "randmusic") | Cambiarlo haría que Android lo trate como otra app y no se pueda actualizar |
