# Funcionalidades de RandMusic (requisito → implementación)

Cada sección dice **qué hace** la función y **en qué archivo** está. Las rutas con `...`
abrevian `src/main/java/com/reproductor/musica`.

## 1. Formatos y lectura de la memoria
- Se consulta **MediaStore** (base de datos de medios de Android) en vez de recorrer carpetas.
- Solo audios marcados como música y de **10 s o más** (evita tonos y notificaciones).
- **ExoPlayer** reproduce mp3, wav, flac, ogg/vorbis, opus, aac, m4a, amr, etc.
- Archivo: `data/.../local/MediaStoreDataSource.kt`.
- Al abrir la app se pide permiso de lectura y luego se escanea. En "Canciones" hay un botón ⟳ para volver a escanear.

### FLAC
- Lo decodifica Android (Android 8.1 o más nuevo), hasta 24 bits / 192 kHz. No requiere nada especial.

### DSD (.dsf / .dff, calidad SACD)
- Android **no** los indexa ni los decodifica. Por eso:
  1. **Carpetas de música** (ícono de carpeta en "Canciones" → `ui/screens/folders/MusicFoldersScreen.kt`):
     el usuario elige carpetas con el selector de Android (permiso permanente); se recorren
     con subcarpetas buscando .dsf/.dff (`data/.../local/DsdDataSource.kt`). Si MediaStore
     sí los tiene, se completan los datos y no se duplican.
  2. Título/artista/álbum/año/pista/portada: etiqueta ID3 (DSF) o DIIN/ID3 (DFF)
     (`domain/.../audio/dsd/Id3Reader.kt`, `DsdFormat.kt`). Las portadas se copian a `cache/dsd_art`.
  3. Reproducción: `player/.../dsd/DsdExtractor.kt` convierte DSD → PCM 24 bits a 88,2 kHz
     (96 kHz en la familia de 48 kHz) con un filtro FIR (`domain/.../audio/dsd/DsdToPcmConverter.kt`).
     Funcionan saltos, ecualizador, amplificador y visualizador.
- Soportado: DSD64, DSD128, DSD256 (DSD512 puede exigir mucho a teléfonos viejos), estéreo y multicanal.
- No soportado: DSD comprimido (DST) ni salida DSD nativa/DoP a DAC externos.

## 2. Formas de ver las canciones
| Vista | Orden |
|---|---|
| Canciones | Alfabético en español (ignora mayúsculas y acentos) |
| Álbumes | Alfabético; dentro del disco por número de pista |
| Artistas | Alfabético; muestra cantidad de discos y canciones |
| Géneros | Alfabético; "Desconocido" si el archivo no trae género |
| Mis listas | Orden en que se agregaron las canciones |

Regla en `domain/.../library/LibraryOrganizer.kt`.

## 3. Vista principal
Controles: retroceder 10 s, anterior, play/pausa, siguiente, adelantar 10 s, aleatorio, stop, repetir
(sin repetir → repetir lista → **repetir canción indefinidamente**), barra de progreso arrastrable,
volumen (del sistema, sincronizado con los botones físicos), botón al ecualizador, botón a temas
y accesos a Canciones / Álbumes / Artistas / Géneros / Mis listas.

- "Anterior": si la canción lleva más de 3 s, vuelve a empezarla; si no, va a la anterior (comportamiento estándar).
- "Stop": pausa y vuelve al segundo 0.

## 4. Modo aleatorio siempre distinto
- Cada vez que se **activa** aleatorio, o se **empieza una lista** con aleatorio activo, se genera un orden nuevo con semilla basada en el reloj (`System.nanoTime()`).
- Al **reactivar** aleatorio: la canción actual queda primera y el resto se mezcla → no se saltea ninguna.
- Botón **"Aleatorio" de una lista**: arranca por una canción elegida al azar y mezcla el resto.
- Funciona para cualquier lista: todas, un álbum, artista, género o lista propia.
- Reglas: `domain/.../usecase/PlaybackUseCases.kt`. Mezcla: `PlaybackService.reshuffle()`.

## 5. Temas de color
**7 temas fijos + 1 personalizado.** Los fijos tienen todos con más de 4 colores: fondo, superficie, 2 tonos de fila, principal, complementario,
texto, texto secundario, degradé de fondo y degradé del visualizador.

| Tema | Principal | Complementario |
|---|---|---|
| **Oscuro (predeterminado)** | Verde #1DB954 | Gris claro / blanco sobre negro |
| Claro | Violeta | Ámbar |
| Rojo | Rojo | Cian |
| Azul | Azul | Naranja |
| Verde | Verde esmeralda | Magenta |
| Amarillo | Amarillo | Violeta |
| Rosa | Fucsia | Turquesa |

El botón play usa un degradé principal → complementario. El tema elegido se guarda.

### 5.1 Tema personalizado (5 colores)
- En **Temas** → tarjeta **Personalizado** → editor (`ui/screens/settings/CustomThemeScreen.kt`).
- El usuario elige **Fondo, Paneles, Principal, Acento y Texto** con barras de tono / intensidad /
  brillo o con 24 colores rápidos. Hay **vista previa en vivo** y aviso si el texto se lee mal
  (contraste WCAG menor a 4.5).
- **Aplicar** guarda los 5 colores (DataStore `custom_colors`) y activa el tema `custom`.
- El resto de la paleta se calcula en `AppPalettes.custom()`: filas alternadas (mezcla de
  fondo y paneles), texto secundario, degradés y color del texto sobre el botón principal.

### 5.2 Colores al azar
- Botón **"Generar colores al azar"** en el editor: arma 5 colores que combinan (tono base +
  acento complementario, triádico o análogo) y que siempre se leen bien (texto con contraste
  11 o más; principal y acento 3 o más). Se ven en la vista previa; se guardan con **Aplicar**.
- **Modo aleatorio** (interruptor): cada vez que se abre la app se generan y aplican colores
  nuevos. Preferencia `random_colors_on_start`. Lógica: `AppPalettes.randomCustomColors()` y
  `SettingsViewModel` (bloque `init`).

## 6. Listas con fondo alternado
Todas las listas (canciones, álbumes, artistas, géneros, listas, selector, bandas del ecualizador)
usan `alternatingRowColor(index)` de `ui/components/Common.kt`.

## 7. Datos de cada fila
- **Canciones:** `#`, nombre, banda, duración (m:ss). La que suena se marca con un ícono.
- **Álbumes:** portada (o imagen de **CD** predeterminada), nombre, banda, **año solo si existe**, cantidad de canciones.

## 8. Visualizador
- **Ondas:** forma de onda real del audio, con brillo y espejo.
- **Barras:** 32 barras de frecuencias (graves a la izquierda) con reflejo y caída suave.
- **Portada:** imagen del álbum o el CD predeterminado.
- Usa `android.media.audiofx.Visualizer`, que exige el permiso **RECORD_AUDIO** (no graba el micrófono).
  Sin permiso se muestra una animación de reposo y un botón para concederlo.
- Solo captura mientras la pantalla está visible (ahorra batería).

## 9. Ecualizador
- Interruptor encendido/apagado.
- **Amplificador de volumen** (arriba de todo): sube el sonido por encima del máximo del
  teléfono, de 0 a **+10 dB** en pasos de 0,5 dB. Usa `LoudnessEnhancer` de Android. Funciona
  aunque el ecualizador esté apagado. Muestra un aviso desde +6 dB (puede distorsionar).
- Presets: Plano, Rock, Pop, Jazz, Clásica, Electrónica, Hip‑Hop, Voces, Más graves, Más agudos.
- Personalizado: al mover cualquier banda se pasa a "Personalizado" partiendo de lo que sonaba.
- Refuerzo de graves (si el teléfono lo soporta).
- Los presets se definen como curvas y se adaptan a las bandas reales de cada teléfono.
- La pantalla está agrupada en recuadros: Amplificador, Ajustes predefinidos, Bandas, Graves.
- Archivos: `ui/screens/equalizer/`, `player/.../effects/AndroidAudioEffects.kt`,
  `domain/.../usecase/EqualizerUseCases.kt`.

## 10. Listas propias
Crear con nombre, renombrar, borrar (con confirmación), agregar canciones (selector con buscador,
o desde el menú ⋮ de cualquier canción → "Agregar a lista" / "Nueva lista…"), quitar canciones
y reproducir/aleatorio. Una canción no se duplica dentro de la misma lista.

## 11. Segundo plano
La música sigue con la pantalla apagada; notificación y pantalla de bloqueo con controles; se pausa
al desconectar auriculares o al entrar una llamada.

### 11.1 Pantalla de bloqueo y notificación (más detalles)
- **Título** de la canción y debajo **Artista · Álbum · Año** (se omite lo desconocido).
- **Portada** del disco; si no tiene, el **CD de RandMusic** (nunca queda el hueco vacío).
- **Barra de progreso** con tiempos (la dibuja Android; se puede arrastrar en Android 10+).
- Botones: anterior · play/pausa · siguiente + **Aleatorio** y **Repetir** con el ícono según su
  estado (aleatorio encendido/apagado; sin repetir / lista / canción). Aleatorio desde el bloqueo
  respeta la regla de siempre: al activarlo, el orden es nuevo.
- Ícono propio (nota musical) en la barra de notificaciones.
- Además viajan género, número de pista y artista del álbum (los usan relojes, autos y Bluetooth).
- Cómo se ve depende de la versión de Android y de la marca del teléfono (cada fabricante dibuja
  su propia pantalla de bloqueo con estos datos).

## 12. Recuadros de vidrio y fondo de mosaico
- **Fondo de todas las pantallas** (`GradientScreen`): degradé del tema + **mosaico** de figuras
  musicales suaves (nota, disco, auriculares, piano, micrófono, radio, parlante…). Cada casilla
  tiene figura, tamaño, giro y desplazamiento propios, siempre iguales (no "bailan").
  Cada pantalla usa otra distribución (`mosaicSeed`).
- **Recuadros** (`GlassPanel`): translúcidos, con borde suave y esquinas redondeadas.
  En **Android 12+** el fondo de detrás se ve **desenfocado** (vidrio esmerilado). En
  versiones anteriores Android no permite desenfocar: quedan solo translúcidos.
- Agrupación:
  - **Vista principal:** visualizador · canción y progreso · controles + volumen · "Tu música".
  - **Listas:** todo el listado va dentro de un recuadro; el mini reproductor flota abajo.
  - **Ecualizador:** amplificador · ajustes · bandas · graves.
  - **Tema personalizado:** vista previa · 5 colores · selector.
- Archivo: `app/.../ui/components/Glass.kt`.

## 13. Nombre e ícono
- Nombre visible **RandMusic** (`res/values/strings.xml`).
- Ícono adaptable: flechas de aleatorio que nacen de dos notas, sobre degradé verde → azul
  petróleo (`res/drawable/ic_launcher_*.xml`). Incluye versión monocroma (íconos temáticos).

## 14. Colaborar (aportes voluntarios)
- Pantalla **Colaborar**: botón ♥ arriba en la vista principal o mosaico "Colaborar" en "Tu música".
- Muestra titular, CBU/CVU (en grupos de 4), alias y banco, con botones **Copiar**,
  **Copiar todo** y **Compartir**.
- Explica qué es el CBU separándolo en partes (banco, sucursal, cuenta, verificadores), los
  pasos para transferir desde la app del banco, que el monto es libre, y consejos de seguridad.
- La app **no** hace transferencias ni maneja dinero: solo muestra y copia los datos.
- ✏️ **Los datos se editan en un solo archivo:** `app/.../ui/screens/donate/DonationInfo.kt`.
  Si el CBU sigue en ceros, la pantalla avisa "Datos de ejemplo"; si está mal tipeado
  (dígitos verificadores), avisa en rojo. Validación: `domain/.../donation/Cbu.kt` (con tests).

## 15. Sitio web
Página de presentación con descarga del APK, demo del aleatorio y prueba de temas.
Ver [SITIO_WEB.md](SITIO_WEB.md).

## 16. Videos (fix3)
- Acceso: mosaico **Videos** en "Tu música" (vista principal).
- **Biblioteca de videos**: pestañas **Todos** (A-Z, ignora acentos) y **Carpetas**
  (Camera, WhatsApp Video, Descargas…; dentro de cada carpeta, los más nuevos primero).
  Cada fila: miniatura (un cuadro del video), duración, carpeta, calidad (720p, 1080p, 4K) y peso.
  Botón ⟳ para volver a buscar. Si no hay videos, botón para dar el permiso.
- **Reproductor a pantalla completa**:
  - imagen con su proporción real; gira sola a horizontal si el video es horizontal
    (botón **Girar pantalla** para cambiarlo); oculta las barras del sistema;
  - toque = mostrar/ocultar controles (se ocultan solos a los 3 s);
    **doble toque** izquierda/derecha = -10 s / +10 s;
  - anterior / -10 s / play-pausa / +10 s / siguiente (sigue con el próximo video de la lista);
  - barra de progreso arrastrable; **velocidad** 0.5x · 0.75x · 1x · 1.25x · 1.5x · 2x;
    **repetir** el video;
  - la pantalla no se apaga mientras se ve; si la app pasa a segundo plano, el video se pausa.
- **Música y video no suenan juntos**: al empezar un video se pausa la música (queda donde estaba).
- Formatos: los que lee ExoPlayer (MP4, MKV, WebM, 3GP, TS, MOV…) con los decodificadores del
  teléfono (H.264 siempre; H.265, VP9 y AV1 según el modelo). Si no se puede, se muestra un aviso.
- No incluido (por ahora): subtítulos, elegir pista de audio, ecualizador en videos, video en
  segundo plano / ventana flotante.
- Radio FM/AM: **no se agregó** (el usuario lo descartó). Motivo técnico: Android no permite que
  una app común use el sintonizador FM (es privado de cada fabricante) y casi ningún teléfono trae AM.
