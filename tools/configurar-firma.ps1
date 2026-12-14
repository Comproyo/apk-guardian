# APK Guardian - crear la firma permanente (UNA sola vez)
# Uso: powershell -ExecutionPolicy Bypass -File .\tools\configurar-firma.ps1
#
# Qué hace:
#  1) Pide a GitHub que genere la clave dentro de GitHub (la clave nunca pasa por el repositorio).
#  2) La guarda como secreto del repositorio, para que cada compilación firme con la misma clave.
#  3) Te deja una copia de respaldo para que la guardes fuera de esta computadora.
#  4) Borra el archivo temporal de GitHub y los archivos temporales de esta computadora.
$ErrorActionPreference = "Continue"

function Escribir([string]$texto, [string]$color = "White") {
    Write-Host $texto -ForegroundColor $color
}

function Terminar([int]$codigo) {
    Write-Host ""
    Read-Host "Pulsa Enter para cerrar"
    exit $codigo
}

Escribir "APK Guardian - firma permanente" "Cyan"
Write-Host ""

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    Escribir "Falta GitHub CLI. Instalalo con: winget install --id GitHub.cli -e" "Yellow"
    Escribir "Cierra y abre PowerShell, ejecuta 'gh auth login' y vuelve a correr este asistente."
    Terminar 1
}

$null = & gh auth status 2>&1
if ($LASTEXITCODE -ne 0) {
    Escribir "No has iniciado sesion en GitHub. Ejecuta: gh auth login" "Yellow"
    Terminar 1
}

# Debe ejecutarse dentro de la carpeta del proyecto.
$repo = (& gh repo view --json nameWithOwner --jq ".nameWithOwner" 2>&1 | Out-String).Trim()
if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($repo)) {
    Escribir "Ejecuta este asistente dentro de la carpeta del proyecto (la que tiene .git)." "Yellow"
    Terminar 1
}
Escribir ("Repositorio: " + $repo) "Green"

# Si ya existe una firma, cambiarla obliga a desinstalar la app en todos los telefonos.
$secretos = (& gh secret list 2>&1 | Out-String)
if ($secretos -match "SIGNING_KEYSTORE_BASE64") {
    Escribir "YA EXISTE una firma configurada." "Yellow"
    Escribir "Crear otra cambia la identidad de la app: Android no dejara instalar encima y habria que desinstalar."
    $confirmar = Read-Host "Escribe CAMBIAR para continuar o Enter para cancelar"
    if ($confirmar -ne "CAMBIAR") {
        Escribir "Cancelado. No se cambio nada."
        Terminar 0
    }
}

Write-Host ""
Escribir "Pidiendo a GitHub que genere la clave..." "Cyan"
& gh workflow run crear-firma.yml 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) {
    Escribir "No se pudo iniciar. Comprueba que subiste la carpeta .github al repositorio (rama main)." "Yellow"
    Terminar 1
}

Start-Sleep -Seconds 10
$idEjecucion = (& gh run list --workflow crear-firma.yml --limit 1 --json databaseId --jq ".[0].databaseId" 2>&1 | Out-String).Trim()
if ([string]::IsNullOrWhiteSpace($idEjecucion)) {
    Escribir "No se encontro la ejecucion. Espera un minuto y vuelve a intentarlo." "Yellow"
    Terminar 1
}

& gh run watch $idEjecucion --exit-status 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) {
    Escribir "La generacion de la clave fallo. Revisa: gh run view $idEjecucion --log-failed" "Yellow"
    Terminar 1
}

$temporal = Join-Path $env:TEMP ("apkguardian-firma-" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Force -Path $temporal | Out-Null
& gh run download $idEjecucion --name apk-guardian-firma --dir $temporal 2>&1 | Out-Null

$archivoClave = Join-Path $temporal "firma.b64.txt"
$archivoPass  = Join-Path $temporal "clave.txt"
if (-not (Test-Path $archivoClave) -or -not (Test-Path $archivoPass)) {
    Escribir "No se pudieron descargar los archivos de la clave." "Yellow"
    Remove-Item $temporal -Recurse -Force -ErrorAction SilentlyContinue
    Terminar 1
}

$clave = (Get-Content $archivoClave -Raw).Trim()
$pass  = (Get-Content $archivoPass -Raw).Trim()

# Respaldo fuera del repositorio (carpeta del Escritorio).
$respaldo = Join-Path $HOME "Desktop\apk-guardian-firma-RESPALDO"
New-Item -ItemType Directory -Force -Path $respaldo | Out-Null
Copy-Item $archivoClave (Join-Path $respaldo "firma.b64.txt") -Force
Copy-Item $archivoPass  (Join-Path $respaldo "clave.txt") -Force

# Guardar como secretos del repositorio.
& gh secret set SIGNING_KEYSTORE_BASE64 --body $clave 2>&1 | Out-Null
$ok1 = ($LASTEXITCODE -eq 0)
& gh secret set SIGNING_PASSWORD --body $pass 2>&1 | Out-Null
$ok2 = ($LASTEXITCODE -eq 0)

# Limpieza: archivo temporal en GitHub y copias temporales locales.
$idArchivo = (& gh api ("repos/{owner}/{repo}/actions/runs/" + $idEjecucion + "/artifacts") --jq ".artifacts[0].id" 2>&1 | Out-String).Trim()
if ($idArchivo -match "^\d+$") {
    & gh api -X DELETE ("repos/{owner}/{repo}/actions/artifacts/" + $idArchivo) 2>&1 | Out-Null
}
Remove-Item $temporal -Recurse -Force -ErrorAction SilentlyContinue
$clave = $null
$pass = $null

Write-Host ""
if ($ok1 -and $ok2) {
    Escribir "LISTO: la firma permanente quedo configurada." "Green"
} else {
    Escribir "No se pudieron guardar los secretos automaticamente." "Yellow"
    Escribir "Puedes agregarlos a mano en GitHub > Settings > Secrets and variables > Actions:"
    Escribir "  SIGNING_KEYSTORE_BASE64 = contenido de firma.b64.txt"
    Escribir "  SIGNING_PASSWORD        = contenido de clave.txt"
}
Write-Host ""
Escribir "MUY IMPORTANTE - guarda el respaldo:" "Yellow"
Escribir ("  Carpeta: " + $respaldo)
Escribir "  Copiala a un lugar seguro FUERA de esta computadora (memoria USB o gestor de contrasenas)"
Escribir "  y despues borrala del Escritorio. Si pierdes la clave, no podras actualizar la app sin desinstalarla."
Escribir "  Nunca la subas a GitHub ni la compartas."
Write-Host ""
Escribir "Siguiente paso: sube un cambio (actualizar.ps1). La primera compilacion con firma nueva obliga a"
Escribir "desinstalar la version anterior UNA vez. Antes crea una copia en Modulos > Copias de seguridad."
Terminar 0
