# 🎵 RandMusic — Reproductor de Música para Android

Reproductor que organiza la música guardada en el teléfono (mp3, wav, flac, ogg, m4a, aac, opus… y también DSD .dsf/.dff).

## Qué hace

| Función | Dónde está |
|---|---|
| Vista principal: play, pausa, stop, anterior, siguiente, retroceder/adelantar 10 s, aleatorio, repetir, volumen | `app/.../ui/screens/player/PlayerScreen.kt` |
| Visualizador: **ondas** o **barras** que se mueven con la música, o **portada** del disco | `app/.../ui/components/visualizer/` |
| Ver la música: todas (A‑Z), por álbum, por artista, por género | `app/.../ui/screens/library/` |
| Listas propias: crear con nombre, renombrar, borrar, agregar y quitar canciones | `app/.../ui/screens/playlists/` |
| Ecualizador: 10 ajustes predefinidos + personalizado + refuerzo de graves + amplificador de volumen (hasta +10 dB) | `app/.../ui/screens/equalizer/` |
| 7 temas de color: Oscuro (predeterminado), Claro, Rojo, Azul, Verde, Amarillo, Rosa | `app/.../ui/theme/AppPalettes.kt` |
| Tema **personalizado**: el usuario elige 5 colores, o los genera **al azar** (botón o modo aleatorio en cada inicio) | `app/.../ui/screens/settings/CustomThemeScreen.kt` |
| **Colaborar**: datos bancarios (CBU/alias) para aportes voluntarios, con explicación del CBU y pasos para transferir | `app/.../ui/screens/donate/` |
| Recuadros de vidrio (desenfoque) y fondo de mosaico musical | `app/.../ui/components/Glass.kt` |
| Música en segundo plano + controles en la notificación | `player/.../service/PlaybackService.kt` |

## Documentación

- [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md) — capas, módulos y patrones de diseño.
- [docs/FUNCIONALIDADES.md](docs/FUNCIONALIDADES.md) — cómo funciona cada requisito.
- [docs/COMPILAR_E_INSTALAR.md](docs/COMPILAR_E_INSTALAR.md) — generar e instalar el APK.
- [docs/GUIA_DE_CAMBIOS.md](docs/GUIA_DE_CAMBIOS.md) — recetas para modificar o agregar funciones.
- [docs/GUIA_DESARROLLADOR.md](docs/GUIA_DESARROLLADOR.md) — **empezá acá**: preparar la PC, ruta de lectura del código, convenciones.
- [docs/SITIO_WEB.md](docs/SITIO_WEB.md) — sitio de presentación (`web/`) y publicación en GitHub Pages.
- [docs/PUBLICAR_APK.md](docs/PUBLICAR_APK.md) — subir el APK (Releases de GitHub) para descargarlo desde la página.
- [docs/GLOSARIO.md](docs/GLOSARIO.md) — términos técnicos explicados en simple.
- `claude.txt` — notas técnicas condensadas del sistema (para retomar el trabajo en otra sesión).

## Tecnologías

Kotlin · Jetpack Compose (Material 3) · Media3/ExoPlayer · Room · DataStore · Coil · Coroutines/Flow.
Android 8.0 (API 26) o superior.
