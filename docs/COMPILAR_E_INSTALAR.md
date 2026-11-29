# Compilar e instalar

## Opción A — Android Studio (la más simple)
1. Instalá [Android Studio](https://developer.android.com/studio).
2. *File → Open* → elegí la carpeta `reproductorMusica`.
3. Esperá la sincronización de Gradle (la primera vez descarga dependencias).
4. Conectá el teléfono con *Depuración USB* activada y tocá ▶ **Run**.
5. Para el instalador: *Build → Generate Signed App Bundle / APK → APK*.

## Opción B — Línea de comandos (Windows)
Requisitos: JDK 17 y Android SDK (plataforma 35 y build-tools 35).

```powershell
# 1) Indicar dónde está el SDK (una sola vez). Crea local.properties con:
#    sdk.dir=C\:\\Users\\TU_USUARIO\\AppData\\Local\\Android\\Sdk

# 2) (Opcional, recomendado) crear la llave de firma propia:
powershell -ExecutionPolicy Bypass -File scripts\crear-keystore.ps1

# 3) Tests + APK:
powershell -ExecutionPolicy Bypass -File scripts\compilar-apk.ps1
```

Resultado: **`instalador\RandMusic.apk`**.

> Sin `keystore.properties`, el APK release se firma con la llave de *debug*: sirve para
> instalar y compartir, pero **no** para publicar en Google Play ni para actualizar una
> instalación firmada con otra llave.

## Instalar el APK en un teléfono
1. Pasá `RandMusic.apk` al teléfono (cable, WhatsApp, Drive, mail…).
2. Abrilo desde el teléfono. Android pedirá permitir **"Instalar apps desconocidas"** para esa app (Archivos, Chrome, etc.): aceptá.
3. Tocá **Instalar**.
4. Al abrir el reproductor, aceptá los permisos de **música y audio**, **notificaciones** y **micrófono**
   (este último solo se usa para que las ondas/barras sigan la música; si lo negás, todo lo demás funciona).

También por USB con ADB: `adb install -r instalador\RandMusic.apk`

## Tests
```powershell
.\gradlew.bat :domain:test
```
Reporte: `domain/build/reports/tests/test/index.html`.

## Problemas comunes
| Error | Solución |
|---|---|
| `SDK location not found` | Crear `local.properties` con `sdk.dir=...` o definir `ANDROID_HOME` |
| `You have not accepted the license agreements` | `sdkmanager --licenses` (o abrir el SDK Manager de Android Studio) |
| La app no muestra música | Verificar permiso "Música y audio" en Ajustes → Apps → RandMusic; tocar ⟳ en Canciones |
| Las ondas no se mueven | Conceder el permiso de micrófono (lo usa el Visualizer de Android) |
| "App no instalada" al actualizar | El APK viejo estaba firmado con otra llave: desinstalar el anterior |
