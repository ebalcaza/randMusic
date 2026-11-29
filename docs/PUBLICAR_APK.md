# Publicar el APK para descargarlo desde la página web

Esta guía explica, paso a paso, cómo subir `RandMusic.apk` a internet para que el botón
**Descargar** de la página (publicada en GitHub Pages) lo baje.

> **Resumen:** subí el proyecto a GitHub (repositorio **público**), activá GitHub Pages,
> creá un **Release** con el APK adjunto y poné el link del Release en `web/app.js`.
> Para cada versión nueva solo hace falta crear otro Release: el link no cambia.

---

## ⚠️ Antes de empezar: archivos que NUNCA hay que subir

| Archivo | Por qué |
|---|---|
| `reproductor-release.jks` | Es la **llave de firma**. Con ella cualquiera podría publicar "actualizaciones" falsas de tu app. |
| `keystore.properties` | Tiene la **contraseña** de la llave. |
| `LLAVE-FIRMA.md` | También tiene la contraseña. |
| `local.properties` | Ruta de tu PC (no sirve a nadie). |

`.gitignore` ya los excluye **si subís con Git o GitHub Desktop**.
**Si subís arrastrando archivos en la página de GitHub, `.gitignore` NO se aplica**: no
arrastres esos archivos.

---

## Paso 1 — Subir el proyecto a GitHub (una sola vez)

1. Creá una cuenta en <https://github.com> (gratis).
2. Arriba a la derecha: **+ → New repository**.
   - Nombre: por ejemplo `randmusic`.
   - Visibilidad: **Public** (necesario para que cualquiera descargue y para usar Pages gratis).
   - Tocá **Create repository**.
3. Subí el proyecto. La forma más simple y segura es **GitHub Desktop**
   (<https://desktop.github.com>):
   - *File → Add local repository* → elegí la carpeta del proyecto
     (si pregunta, *create a repository* aquí).
   - Revisá la lista de archivos: **no deben aparecer** los de la tabla de arriba.
   - Escribí un mensaje (ej. "Primera versión") → **Commit to main** → **Publish repository**
     (elegí el repositorio que creaste y desmarcá "Keep this code private").

   <details><summary>Con la línea de comandos (alternativa)</summary>

   ```powershell
   git init
   git add .
   git status          # verificá que NO aparezcan .jks, keystore.properties ni LLAVE-FIRMA.md
   git commit -m "Primera versión"
   git branch -M main
   git remote add origin https://github.com/TU-USUARIO/randmusic.git
   git push -u origin main
   ```
   </details>

## Paso 2 — Activar la página web (una sola vez)

1. En el repositorio: **Settings → Pages**.
2. En *Build and deployment → Source* elegí **GitHub Actions**.
3. Andá a la pestaña **Actions**: vas a ver "Publicar sitio web". Si no arrancó solo,
   entrá y tocá **Run workflow**.
4. Al terminar (tilde verde), la página queda en:
   `https://TU-USUARIO.github.io/randmusic/`

## Paso 3 — Subir el APK como "Release" (recomendado)

Un *Release* es una versión publicada del proyecto con archivos adjuntos. GitHub da un
link fijo que siempre apunta al APK de la **última** versión.

1. Compilá el APK: `scripts\compilar-apk.ps1` → queda en `instalador\RandMusic.apk`.
2. En el repositorio: columna derecha → **Releases → Create a new release**
   (o *Draft a new release*).
3. Completá:
   - **Choose a tag:** escribí `v1.3` (la versión de `versionName`) → *Create new tag*.
   - **Release title:** `RandMusic 1.3`.
   - **Descripción:** qué hay de nuevo (ej. "Tema personalizado, amplificador, colaborar").
4. En **Attach binaries**, arrastrá `instalador\RandMusic.apk`.
   ⚠️ El archivo tiene que llamarse **exactamente** `RandMusic.apk`.
5. Tocá **Publish release**.

<details><summary>Con la línea de comandos (GitHub CLI)</summary>

```powershell
gh release create v1.3 instalador\RandMusic.apk --title "RandMusic 1.3" --notes "Novedades..."
```
</details>

## Paso 4 — Apuntar el botón "Descargar" al Release (una sola vez)

1. Abrí `web/app.js` y buscá `DOWNLOAD_URL` (está al principio, marcado con ✏️).
2. Cambialo por (con tu usuario y nombre de repositorio):
   ```js
   const DOWNLOAD_URL = "https://github.com/TU-USUARIO/randmusic/releases/latest/download/RandMusic.apk";
   ```
3. Subí el cambio (GitHub Desktop: *Commit* → *Push origin*). La página se actualiza sola
   en 1 o 2 minutos.
4. Probá: abrí la página desde el teléfono y tocá **Descargar**.

---

## Publicar una versión nueva (cada vez)

1. Subí `versionCode` (+1) y `versionName` en `app/build.gradle.kts`.
2. `scripts\compilar-apk.ps1` (firma con la **misma llave** de siempre).
3. Creá un Release nuevo (`v1.3`, `v1.4`…) adjuntando `RandMusic.apk` con el mismo nombre.
4. Listo: el link `releases/latest/download/RandMusic.apk` ya baja la versión nueva.
   **No hace falta tocar la página.**

Los usuarios que ya la tienen instalada pueden instalar la nueva encima, sin perder sus listas,
porque está firmada con la misma llave.

---

## Opción B — APK dentro del sitio (sin Releases)

`scripts\compilar-apk.ps1` ya copia el APK a `web\descargas\RandMusic.apk`, y por defecto
`DOWNLOAD_URL` apunta ahí (`"descargas/RandMusic.apk"`). Solo hay que subir ese archivo con
el resto del sitio.

- ✅ No hay que crear Releases.
- ❌ Cada versión queda guardada para siempre en el historial del repositorio (lo hace pesado
  con el tiempo) y no queda un registro ordenado de versiones.

Para un proyecto que va a tener varias versiones, conviene la **Opción A (Releases)**.

---

## Problemas comunes

| Problema | Solución |
|---|---|
| El botón da **404** | El repositorio es privado, el Release no está publicado (sigue como *draft*), o el archivo no se llama exactamente `RandMusic.apk`. |
| La página no se actualiza | Pestaña **Actions**: revisá que "Publicar sitio web" haya terminado en verde. El navegador puede mostrar la versión vieja: recargá con Ctrl+F5. |
| Chrome avisa "este archivo puede ser peligroso" | Es normal con cualquier APK fuera de la Play Store. El usuario elige "Descargar de todos modos". |
| "App no instalada" al actualizar | El APK nuevo se firmó con otra llave. Usá siempre `reproductor-release.jks`. |
| Subí la llave por error | Borrala del repositorio **y** creá una llave nueva: la vieja ya no es secreta. (Los usuarios tendrán que desinstalar y reinstalar una vez.) |
