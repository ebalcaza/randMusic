# =====================================================================
# compilar-apk.ps1 — genera el APK instalador
# ---------------------------------------------------------------------
# Uso (desde la carpeta del proyecto):
#   powershell -ExecutionPolicy Bypass -File scripts\compilar-apk.ps1
#
# Requisitos:
#   - JAVA_HOME apuntando a un JDK 17 (o Android Studio instalado).
#   - Android SDK: variable ANDROID_HOME o archivo local.properties con
#     sdk.dir=C\:\\ruta\\al\\sdk  (Android Studio lo crea solo).
#
# Resultado: instalador\RandMusic.apk
# =====================================================================

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

# Si no hay JAVA_HOME, intenta usar el Java de Android Studio.
if (-not $env:JAVA_HOME) {
    $studioJbr = "C:\Program Files\Android\Android Studio\jbr"
    if (Test-Path $studioJbr) { $env:JAVA_HOME = $studioJbr }
}

Write-Host "Ejecutando tests del dominio..." -ForegroundColor Cyan
& .\gradlew.bat :domain:test
if ($LASTEXITCODE -ne 0) { throw "Fallaron los tests." }

Write-Host "Compilando APK release..." -ForegroundColor Cyan
& .\gradlew.bat :app:assembleRelease
if ($LASTEXITCODE -ne 0) { throw "Falló la compilación." }

New-Item -ItemType Directory -Force (Join-Path $root "instalador") | Out-Null
Copy-Item "app\build\outputs\apk\release\app-release.apk" "instalador\RandMusic.apk" -Force
# Copia también al sitio web (botón "Descargar" de web\index.html).
New-Item -ItemType Directory -Force (Join-Path $root "web\descargas") | Out-Null
Copy-Item "instalador\RandMusic.apk" "web\descargas\RandMusic.apk" -Force
Write-Host "Listo: instalador\RandMusic.apk (y copia en web\descargas\)" -ForegroundColor Green
