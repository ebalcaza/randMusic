# Sitio web de RandMusic (GitHub Pages)

El sitio está en la carpeta **`web/`** y no necesita compilarse: es HTML, CSS y JavaScript.

| Archivo | Qué es |
|---|---|
| `web/index.html` | La página: portada, características, demo del aleatorio, temas, instalación |
| `web/styles.css` | Estilos (colores del tema Oscuro, recuadros de vidrio, mosaico musical) |
| `web/app.js` | Demos: barras del visualizador, mezcla aleatoria, cambio de temas |
| `web/assets/logo.svg` | Logo (mismo dibujo que el ícono de la app) |
| `web/descargas/RandMusic.apk` | El instalador que se baja con el botón "Descargar" |
| `.github/workflows/pages.yml` | Publica `web/` automáticamente en GitHub Pages |

## Verlo en tu PC
Abrí `web/index.html` con doble clic (se ve en el navegador).

## Publicarlo en GitHub Pages (una sola vez)
1. Creá un repositorio en GitHub y subí el proyecto a la rama `main`.
   > `.gitignore` ya excluye la llave (`*.jks`, `keystore.properties`, `LLAVE-FIRMA.md`).
2. En GitHub: **Settings → Pages → Build and deployment → Source: "GitHub Actions"**.
3. Listo: cada vez que subas cambios en `web/`, el sitio se actualiza solo.
   La dirección será `https://TU-USUARIO.github.io/NOMBRE-DEL-REPO/`.

## Actualizar el APK que se descarga
El link de todos los botones "Descargar" se cambia en **un solo lugar**: `DOWNLOAD_URL`
al principio de `web/app.js`.

Guía completa (Releases de GitHub, versiones nuevas, problemas comunes):
**[PUBLICAR_APK.md](PUBLICAR_APK.md)**.
