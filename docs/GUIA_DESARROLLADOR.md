# Guía para desarrolladores de RandMusic

Bienvenido/a. Esta guía es el **punto de partida** para cualquiera que quiera entender o
modificar RandMusic. Está escrita en lenguaje simple: no hace falta ser experto en Android.

## Mapa de la documentación

| Documento | Leelo cuando… |
|---|---|
| **GUIA_DESARROLLADOR.md** (este) | Empezás: preparar la PC, recorrer el código, convenciones |
| [ARQUITECTURA.md](ARQUITECTURA.md) | Querés entender cómo están organizadas las capas y por qué |
| [FUNCIONALIDADES.md](FUNCIONALIDADES.md) | Querés saber qué hace cada función y en qué archivo está |
| [GUIA_DE_CAMBIOS.md](GUIA_DE_CAMBIOS.md) | Vas a cambiar o agregar algo (recetas paso a paso) |
| [COMPILAR_E_INSTALAR.md](COMPILAR_E_INSTALAR.md) | Necesitás generar el APK o instalarlo |
| [SITIO_WEB.md](SITIO_WEB.md) | Vas a tocar el sitio de presentación (`web/`) |
| [PUBLICAR_APK.md](PUBLICAR_APK.md) | Querés subir el APK para que se descargue desde la página |
| [GLOSARIO.md](GLOSARIO.md) | Aparece una palabra que no conocés (StateFlow, milibeles, Composable…) |
| `claude.txt` (raíz) | Notas técnicas condensadas + historial de cambios |

---

## 1. Preparar la computadora

1. Instalá **Android Studio** (trae Java 17 y el Android SDK).
2. *File → Open* → elegí la carpeta del proyecto. Esperá que termine "Gradle sync".
3. Para probar en un teléfono: activá *Opciones de desarrollador → Depuración USB*,
   conectalo y tocá ▶ **Run**.

Sin Android Studio también se puede: ver [COMPILAR_E_INSTALAR.md](COMPILAR_E_INSTALAR.md).

> 💡 **PC con poca memoria:** compilá con `gradlew --no-daemon ...`. En `gradle.properties`
> ya está configurado para usar poca RAM (2 tareas en paralelo, Kotlin dentro de Gradle).

## 2. Lo mínimo que hay que saber de las tecnologías

| Tecnología | En una línea |
|---|---|
| **Kotlin** | El lenguaje. Parecido a Java pero más corto y seguro con los nulos (`?`). |
| **Jetpack Compose** | La interfaz se escribe con funciones `@Composable` que "describen" la pantalla según un estado. Si el estado cambia, Compose la redibuja sola. |
| **ViewModel** | Guarda el estado de una pantalla y sobrevive a girar el teléfono. |
| **Flow / StateFlow** | "Tubos" de datos que avisan cuando algo cambia. La UI los observa. |
| **Coroutines** (`launch`, `suspend`) | Tareas en segundo plano sin congelar la pantalla. |
| **Media3 / ExoPlayer** | El motor que reproduce el audio y muestra la notificación. |
| **Room** | Base de datos (listas de reproducción). |
| **DataStore** | Preferencias (tema, ecualizador, amplificador…). |

Más términos en el [GLOSARIO.md](GLOSARIO.md).

## 3. Ruta de lectura del código (en este orden)

Leer en este orden te da el panorama completo en ~1 hora:

| # | Archivo | Qué vas a aprender |
|---|---|---|
| 1 | `domain/.../model/Music.kt` | Qué es una canción, un álbum, una lista |
| 2 | `domain/.../model/Playback.kt` y `Settings.kt` | Estado del reproductor y preferencias |
| 3 | `domain/.../repository/Repositories.kt` y `player/PlayerContracts.kt` | Los **contratos**: qué se le puede pedir a cada parte |
| 4 | `domain/.../usecase/*.kt` | Las **reglas**: qué pasa al tocar "aleatorio", al mover una banda… |
| 5 | `app/.../di/AppContainer.kt` | Cómo se conecta todo (el único lugar que conoce las clases concretas) |
| 6 | `app/.../MainActivity.kt` | Permisos y tema al abrir la app |
| 7 | `app/.../ui/navigation/AppNavHost.kt` | Mapa de pantallas |
| 8 | `app/.../ui/screens/player/PlayerViewModel.kt` + `PlayerScreen.kt` | La vista principal completa |
| 9 | `app/.../ui/components/Common.kt` + `Glass.kt` | Fondo de mosaico y recuadros de vidrio |
| 10 | `app/.../ui/theme/AppPalettes.kt` | Temas y tema personalizado |
| 11 | `player/.../service/PlaybackService.kt` | Cómo suena la música en segundo plano |
| 12 | `player/.../effects/AndroidAudioEffects.kt` | Ecualizador, graves, amplificador y visualizador |
| 13 | `data/.../local/MediaStoreDataSource.kt` | Cómo se encuentran las canciones del teléfono |

> Las rutas usan `...` para abreviar `src/main/java/com/reproductor/musica` (o `kotlin`
> en `:domain`). En Android Studio: **Ctrl+Shift+N** y escribí el nombre del archivo.

## 4. Cómo están escritos los comentarios

Todo el código está comentado **en español** y con el mismo estilo, para que se pueda
leer de corrido:

| Marca | Significado |
|---|---|
| Bloque `=====` arriba de una clase | Encabezado: qué es el archivo/clase y para qué sirve |
| `/** ... */` | Documentación (KDoc) de una clase, función o propiedad. Android Studio la muestra al pasar el mouse |
| `// ---------- N. Sección ----------` | Separa partes de una pantalla larga, en el orden en que se ven |
| `TIP:` | Cómo cambiar o extender eso (receta corta) |
| `Patrón X:` | Qué patrón de diseño se usa ahí (ver ARQUITECTURA.md) |
| `@param`, `@property` | Qué significa cada parámetro o campo |

**Al agregar código, seguí el mismo estilo.** Comentá el *por qué*, no lo obvio:
`// suma 1` no ayuda; `// MediaStore guarda disco*1000 + pista` sí.

## 5. Convenciones

- **Idioma:** nombres de clases/funciones en inglés (estándar de Android), comentarios y
  textos de pantalla en español.
- **Una regla de negocio = un caso de uso** en `:domain/usecase` (clase con `operator fun invoke`).
- **Pantallas "sin estado":** reciben el estado y funciones `onAlgo()`; no guardan datos
  propios (salvo detalles visuales como un menú abierto).
- **Colores:** nunca escribas un color fijo en una pantalla; usá `LocalPalette.current`.
- **Recuadros:** para agrupar secciones usá `GlassPanel` (no armes bordes a mano).
- **Fondo:** toda pantalla nueva va dentro de `GradientScreen(mosaicSeed = número)`.
- **Textos largos o repetidos:** `res/values/strings.xml`.
- **Versiones:** subí `versionCode` y `versionName` en `app/build.gradle.kts` antes de cada
  instalador nuevo. Firmá siempre con la misma llave (ver `LLAVE-FIRMA.md`, archivo privado).

## 6. Probar y depurar

| Qué | Cómo |
|---|---|
| Tests del dominio (en la PC, segundos) | `gradlew :domain:test` |
| Ver que todo compila sin armar el APK | `gradlew :app:compileDebugKotlin` |
| Probar en el teléfono | ▶ Run en Android Studio, o instalar `app-debug.apk` |
| Ver mensajes de error | Android Studio → **Logcat**, filtrar por `AudioEffects` o `com.reproductor.musica` |

Los efectos de audio (ecualizador, amplificador, visualizador) **solo existen en un teléfono
real**; en el emulador pueden no estar disponibles.

## 7. Checklist antes de entregar un cambio

- [ ] ¿Está en la capa correcta? (regla → dominio; datos → data; sonido → player; vista → app)
- [ ] ¿Compila? (`gradlew :app:compileDebugKotlin`) ¿Pasan los tests? (`gradlew :domain:test`)
- [ ] ¿Lo probaste en un teléfono, con tema oscuro y claro?
- [ ] ¿Comentaste lo nuevo con el estilo de arriba?
- [ ] ¿Actualizaste la documentación (`docs/`) y el **HISTORIAL** de `claude.txt`?
- [ ] Si cambia algo visible para el usuario, ¿actualizaste el sitio (`web/index.html`)?
