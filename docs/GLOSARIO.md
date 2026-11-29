# Glosario

Palabras que aparecen en el código y la documentación, explicadas en lenguaje simple.

## Android y Kotlin

| Término | Qué es |
|---|---|
| **Activity** | Una "ventana" de Android. RandMusic tiene una sola: `MainActivity`; las pantallas internas las maneja Compose. |
| **Application** | Objeto que existe mientras la app está abierta. El nuestro es `MusicApp` y crea el `AppContainer`. |
| **Service (servicio)** | Parte de la app que sigue funcionando sin pantalla. `PlaybackService` mantiene la música sonando. |
| **Permiso** | Autorización que el usuario da (leer música, notificaciones, micrófono). Se piden en `MainActivity`. |
| **MediaStore** | Base de datos de Android con todos los archivos de audio, fotos y videos del teléfono. |
| **Uri** | "Dirección" de un archivo dentro de Android (ej. `content://media/external/audio/media/42`). |
| **Gradle / módulo** | Gradle compila el proyecto. Cada módulo (`:app`, `:domain`, `:data`, `:player`) se compila por separado. |
| **APK** | El archivo instalador de una app Android. |
| **applicationId** | Nombre único de la app en Android (`com.reproductor.musica`). Si cambia, Android la considera otra app. |
| **versionCode / versionName** | Número interno (debe subir en cada versión) y número visible ("1.1"). |
| **R8 / minify** | Herramienta que achica el APK release quitando código que no se usa. |
| **Keystore / llave de firma** | Archivo que "firma" el APK. Las actualizaciones deben llevar la misma firma. |
| **suspend / coroutine** | Función que puede esperar (leer disco, base de datos) sin congelar la pantalla. |
| **data class** | Clase de Kotlin que solo guarda datos (ej. `Song`). Se compara por contenido. |
| **object** | Clase de Kotlin con una única instancia (ej. `AppPalettes`). |
| **lazy** | Se crea la primera vez que se usa, no antes. |

## Compose (interfaz)

| Término | Qué es |
|---|---|
| **@Composable** | Función que dibuja una parte de la pantalla. |
| **Recomposición** | Cuando cambia un estado, Compose vuelve a ejecutar las funciones afectadas y redibuja. |
| **remember / mutableStateOf** | Guardar un valor que, al cambiar, redibuja la pantalla. |
| **Modifier** | Cadena de ajustes de un elemento: tamaño, margen, fondo, borde, clic… El **orden importa**. |
| **CompositionLocal** (`LocalPalette`, `LocalMosaic`) | Valor disponible para todas las funciones de adentro sin pasarlo por parámetro. |
| **LazyColumn / LazyVerticalGrid** | Lista / grilla que solo dibuja lo que se ve (rápida con miles de canciones). |
| **Brush / degradé** | Pintura con transición de colores. |
| **Material 3** | Biblioteca de componentes de Google (botones, sliders, diálogos). |

## Arquitectura

| Término | Qué es |
|---|---|
| **Dominio** | Las reglas del reproductor, sin nada de Android (`:domain`). |
| **Caso de uso** | Clase con UNA regla (ej. `ToggleShuffleUseCase`). Se llama como función: `toggleShuffle()`. |
| **Repositorio** | Interfaz para pedir/guardar datos sin saber de dónde vienen. |
| **Contrato / interfaz** | Lista de lo que algo sabe hacer, sin decir cómo. |
| **ViewModel** | Intermediario entre una pantalla y el dominio; guarda su estado. |
| **Flow / StateFlow** | Flujo de datos observable. `StateFlow` siempre tiene un valor actual. |
| **UiState** | `data class` con todo lo que una pantalla necesita para dibujarse. |
| **AppContainer** | Lugar único donde se crean y conectan todas las piezas (inyección de dependencias manual). |
| **Fuente única de verdad** | Un dato se guarda en un solo lugar y todos lo leen de ahí (ej. preferencias del ecualizador). |

## Audio

| Término | Qué es |
|---|---|
| **ExoPlayer / Media3** | Motor de reproducción de Google. |
| **MediaSession / MediaController** | Sesión que publica la música a Android (notificación, auriculares); el controlador le manda órdenes desde la UI. |
| **Sesión de audio (audioSessionId)** | Número que identifica el sonido de nuestro reproductor; los efectos se "enganchan" a él. |
| **Equalizer** | Efecto que sube/baja frecuencias por **bandas** (graves, medios, agudos). |
| **BassBoost** | Efecto de refuerzo de graves. |
| **LoudnessEnhancer** | Efecto que sube el volumen por encima del máximo normal (nuestro **amplificador**). |
| **Visualizer** | Efecto que entrega la forma de onda y las frecuencias para dibujar ondas y barras. |
| **dB (decibel)** | Unidad de volumen. +6 dB ≈ el doble de presión sonora. |
| **mB (milibel)** | Centésima de decibel: 1000 mB = 10 dB. Android usa milibeles. |
| **FFT** | Cálculo que separa el sonido en frecuencias (para las barras). |
| **Shuffle order** | Orden aleatorio de la cola de reproducción. |

## Diseño

| Término | Qué es |
|---|---|
| **Paleta / tema** | Conjunto de colores de la interfaz (`AppPalette`). |
| **Complementario** | Color opuesto al principal en el círculo cromático; se usa para acentos. |
| **Luminancia** | Qué tan claro es un color (0 = negro, 1 = blanco). |
| **Contraste WCAG** | Medida estándar de legibilidad entre texto y fondo (4.5 o más = se lee bien). |
| **Glassmorphism / vidrio esmerilado** | Recuadro translúcido que deja ver el fondo desenfocado (`GlassPanel`). |
| **Mosaico** | Fondo con figuras musicales repetidas y suaves (`MusicMosaic`). |
| **HSV** | Forma de describir un color por Tono, Saturación (intensidad) y Valor (brillo). |

## Video (fix3)

| Término | Qué es |
|---|---|
| **SurfaceView** | Vista de Android donde el decodificador dibuja directamente los cuadros del video (rápido y sin gastar batería extra). |
| **VideoSurfaceBinder** | Interfaz chica de `:player` que conecta una `SurfaceView` de la pantalla con el reproductor de video. |
| **Decodificador (códec)** | Parte del teléfono que convierte el video comprimido (H.264, H.265, VP9, AV1) en imágenes. |
| **Contenedor** | Formato del archivo que guarda video + audio (MP4, MKV, WebM…). |
| **Proporción (aspect ratio)** | Ancho ÷ alto de la imagen (16:9, 9:16…). Se respeta para no deformar. |
| **Foco de audio** | Regla de Android: una sola app "suena" a la vez; al empezar un video, la música se pausa. |
