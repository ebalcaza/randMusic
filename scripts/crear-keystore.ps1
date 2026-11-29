# =====================================================================
# crear-keystore.ps1 — crea la llave para firmar el APK instalador
# ---------------------------------------------------------------------
# Se ejecuta UNA sola vez. Genera:
#   - reproductor-release.jks  (la llave; GUARDALA, sin ella no podés
#                               publicar actualizaciones de la app)
#   - keystore.properties      (datos que lee app/build.gradle.kts)
#
# Uso (desde la carpeta del proyecto):
#   powershell -ExecutionPolicy Bypass -File scripts\crear-keystore.ps1
#
# Requiere Java (keytool). Si JAVA_HOME no está definido, usa el que
# venga en el PATH (por ejemplo el de Android Studio: jbr\bin).
# =====================================================================

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$jks = Join-Path $root "reproductor-release.jks"
$props = Join-Path $root "keystore.properties"

if (Test-Path $jks) {
    Write-Host "Ya existe $jks. No se sobrescribe." -ForegroundColor Yellow
    exit 0
}

$keytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin\keytool.exe" } else { "keytool" }

$pass = Read-Host "Elegí una contraseña para la llave (mínimo 6 caracteres)"
if ($pass.Length -lt 6) { throw "La contraseña debe tener al menos 6 caracteres." }

& $keytool -genkeypair -v `
    -keystore $jks -storepass $pass -keypass $pass `
    -alias reproductor -keyalg RSA -keysize 2048 -validity 10000 `
    -dname "CN=Reproductor, OU=Desarrollo, O=Reproductor, C=AR"

@"
storeFile=reproductor-release.jks
storePassword=$pass
keyAlias=reproductor
keyPassword=$pass
"@ | Out-File -Encoding ascii $props

Write-Host "Listo. Llave creada en $jks" -ForegroundColor Green
Write-Host "IMPORTANTE: guarda una copia de la llave y de la contraseña en un lugar seguro."
