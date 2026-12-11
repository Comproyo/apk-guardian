# APK Guardian - activar Device Owner desde Windows
# Hace por ti: encontrar o descargar ADB, comprobar el telefono, avisar de las cuentas
# y ejecutar el comando oficial de Android. No usa root ni borra datos.
$ErrorActionPreference = "Continue"
$ProgressPreference = "SilentlyContinue"
try { [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12 } catch { }

$paquete  = "com.apkguardian"
$receptor = "com.apkguardian/.admin.AdminReceiver"

function Escribir([string]$texto, [string]$color = "White") {
    Write-Host $texto -ForegroundColor $color
}

function Terminar([int]$codigo) {
    Write-Host ""
    Read-Host "Pulsa Enter para cerrar"
    exit $codigo
}

function Nombre-Cuenta([string]$tipo) {
    if ($tipo -eq "com.google") { return "Google" }
    if ($tipo -like "com.xiaomi*") { return "Xiaomi" }
    if ($tipo -eq "com.osp.app.signin") { return "Samsung" }
    if ($tipo -like "com.motorola*") { return "Motorola" }
    if ($tipo -like "com.huawei*") { return "Huawei" }
    if ($tipo -like "com.oppo*" -or $tipo -like "com.heytap*") { return "Oppo" }
    if ($tipo -eq "com.whatsapp") { return "WhatsApp" }
    if ($tipo -like "com.microsoft*") { return "Microsoft" }
    return "otra"
}

function Obtener-Adb {
    $existente = Get-Command adb -ErrorAction SilentlyContinue
    if ($existente) { return $existente.Source }
    $base = Join-Path $env:LOCALAPPDATA "apk-guardian"
    $adb = Join-Path $base "platform-tools\adb.exe"
    if (-not (Test-Path $adb)) {
        Escribir "Descargando las herramientas oficiales de Google (platform-tools)..." "Cyan"
        New-Item -ItemType Directory -Force -Path $base | Out-Null
        $zip = Join-Path $env:TEMP "platform-tools-apkguardian.zip"
        try {
            Invoke-WebRequest -Uri "https://dl.google.com/android/repository/platform-tools-latest-windows.zip" -OutFile $zip -UseBasicParsing
            Expand-Archive -Path $zip -DestinationPath $base -Force
        } catch {
            Escribir "No se pudo descargar platform-tools. Revisa tu conexion a internet." "Red"
            Terminar 1
        }
        Remove-Item $zip -ErrorAction SilentlyContinue
    }
    return $adb
}

Escribir "APK Guardian - activar Device Owner" "Cyan"
Escribir "Este asistente ejecuta el comando oficial de Android. No usa root ni borra datos."
Write-Host ""

$adb = Obtener-Adb
& $adb start-server 2>&1 | Out-Null

# 1) Telefono conectado y autorizado
$lineas = @(& $adb devices 2>&1 | ForEach-Object { "$_" })
$listos = @($lineas | Where-Object { $_ -match "^\S+\s+device\s*$" })
$sinAutorizar = @($lineas | Where-Object { $_ -match "^\S+\s+unauthorized\s*$" })

if ($listos.Count -eq 0 -and $sinAutorizar.Count -gt 0) {
    Escribir "El telefono esta conectado pero no autorizado." "Yellow"
    Escribir "Mira la pantalla del telefono y acepta 'Permitir depuracion USB'. Despues vuelve a ejecutar este asistente."
    Terminar 1
}
if ($listos.Count -eq 0) {
    Escribir "No se encontro ningun telefono." "Yellow"
    Escribir "1) Conecta el telefono por cable USB."
    Escribir "2) Activa Opciones de desarrollador > Depuracion USB."
    Escribir "   En Xiaomi, Redmi y POCO activa tambien 'Depuracion USB (ajustes de seguridad)'."
    Escribir "3) Acepta el aviso en la pantalla del telefono y vuelve a ejecutar este asistente."
    Terminar 1
}
if ($listos.Count -gt 1) {
    Escribir "Hay mas de un dispositivo conectado. Deja solo el telefono que quieres proteger." "Yellow"
    Terminar 1
}
Escribir "Telefono detectado." "Green"

# 2) APK Guardian instalada
$instalados = (& $adb shell pm list packages $paquete 2>&1 | Out-String)
if ($instalados -notmatch ("package:" + [regex]::Escape($paquete) + "\s")) {
    Escribir "APK Guardian no esta instalada en el telefono. Instalala primero." "Yellow"
    Terminar 1
}

# 3) Ya es Device Owner?
$estado = (& $adb shell dumpsys device_policy 2>&1 | Out-String)
if ($estado -match "Device Owner:[\s\S]{0,300}com\.apkguardian") {
    Escribir "APK Guardian ya es Device Owner. No hay nada que hacer." "Green"
    Terminar 0
}

# 4) Cuentas del telefono (solo se muestra el tipo, no los nombres)
$cuentasTxt = (& $adb shell dumpsys account 2>&1 | Out-String)
$tipos = @()
foreach ($m in [regex]::Matches($cuentasTxt, "Account \{name=[^,]*, type=([^\}]+)\}")) {
    $tipos += $m.Groups[1].Value.Trim()
}
$tipos = @($tipos | Sort-Object -Unique)

if ($tipos.Count -gt 0) {
    Escribir "Cuentas encontradas en el telefono:" "Yellow"
    foreach ($t in $tipos) { Escribir ("  - " + $t + "  (" + (Nombre-Cuenta $t) + ")") }
    Escribir "Android suele rechazar Device Owner si hay cuentas, pero se prueba igual:"
    Escribir "si alguna es compatible, no tendras que quitar nada."
} else {
    Escribir "No hay cuentas en el telefono. Perfecto." "Green"
}
Write-Host ""
$respuesta = Read-Host "Escribe SI para activar Device Owner"
if ($respuesta -notmatch "^(si|SI|Si|sI)$") {
    Escribir "Cancelado. No se cambio nada."
    Terminar 0
}

# 5) Comando oficial
Write-Host ""
$salida = (& $adb shell dpm set-device-owner $receptor 2>&1 | Out-String)
Write-Host $salida

if ($salida -match "Success") {
    Escribir "LISTO: Device Owner activado." "Green"
    Escribir "Abre APK Guardian > Modulos > Administracion avanzada: lo detecta solo."
    Escribir "Ya puedes volver a agregar tus cuentas y apagar la Depuracion USB."
    Terminar 0
}

if ($salida -match "accounts on the device" -or $salida -match "already some accounts") {
    Escribir "Android lo rechazo por las cuentas del telefono." "Yellow"
    Escribir "Tienes dos caminos:"
    Escribir "  A) Quitar las cuentas solo un momento, volver a ejecutar este asistente y luego volver a agregarlas."
    Escribir "     Antes, haz copia de tus datos. En Samsung y Xiaomi revisa que tus contactos esten sincronizados."
    Escribir "  B) No quitar nada: en APK Guardian > Administracion avanzada, la Opcion 2 funciona con tus cuentas puestas."
    Terminar 1
}
if ($salida -match "MANAGE_DEVICE_ADMINS") {
    Escribir "El telefono bloquea este comando por seguridad." "Yellow"
    Escribir "En Xiaomi, Redmi y POCO activa 'Depuracion USB (ajustes de seguridad)' en Opciones de desarrollador"
    Escribir "(puede pedir iniciar sesion con la cuenta Xiaomi) y vuelve a ejecutar este asistente."
    Terminar 1
}
if ($salida -match "users on the device" -or $salida -match "several users" -or $salida -match "provisioned") {
    Escribir "Android lo rechazo porque hay mas de un usuario o perfil." "Yellow"
    Escribir "Elimina perfil de trabajo, Carpeta segura, segundo espacio o usuarios invitados y vuelve a intentarlo."
    Terminar 1
}
if ($salida -match "already.*owner") {
    Escribir "El telefono ya tiene otro propietario de dispositivo." "Yellow"
    Terminar 1
}
Escribir "No se pudo activar. Copia el mensaje de arriba y envialo para revisarlo." "Yellow"
Terminar 1
