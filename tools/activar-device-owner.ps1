# APK Guardian - activar Device Owner desde Windows
# Uso normal:      powershell -ExecutionPolicy Bypass -File .\tools\activar-device-owner.ps1
# Solo diagnostico: powershell -ExecutionPolicy Bypass -File .\tools\activar-device-owner.ps1 -SoloRevisar
param([switch]$SoloRevisar)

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

# Ejecuta adb sin mostrar los errores en rojo de PowerShell y devuelve todo el texto.
function Ejecutar-Adb([string[]]$argumentos) {
    $anterior = $ErrorActionPreference
    $ErrorActionPreference = "SilentlyContinue"
    $texto = (& $adb @argumentos 2>&1 | Out-String)
    $ErrorActionPreference = $anterior
    return $texto
}

function Nombre-Cuenta([string]$tipo) {
    if ($tipo -eq "com.google") { return "cuenta de Google" }
    if ($tipo -like "com.google.android.apps.tachyon*") { return "Google Meet" }
    if ($tipo -like "com.xiaomi*") { return "cuenta Xiaomi" }
    if ($tipo -eq "com.osp.app.signin") { return "cuenta Samsung" }
    if ($tipo -like "com.samsung*") { return "servicios Samsung" }
    if ($tipo -like "com.motorola*") { return "Motorola" }
    if ($tipo -like "com.huawei*") { return "Huawei" }
    if ($tipo -like "com.oppo*" -or $tipo -like "com.heytap*") { return "Oppo" }
    if ($tipo -like "com.whatsapp*") { return "WhatsApp" }
    if ($tipo -like "com.zhiliaoapp*") { return "TikTok" }
    if ($tipo -like "com.microsoft*") { return "Microsoft" }
    return "cuenta de una app"
}

function Pista-Usuario([string]$nombre) {
    $n = $nombre.ToLower()
    if ($n -match "secure|segura") {
        return "Carpeta segura: Ajustes > Seguridad y privacidad > Mas ajustes de seguridad > Carpeta segura > Mas > Ajustes > Desinstalar. Antes mueve fuera lo que quieras conservar."
    }
    if ($n -match "dual|doble") {
        return "Messenger doble: Ajustes > Funciones avanzadas > Messenger doble. Al apagarlo se BORRAN los datos de la app duplicada."
    }
    if ($n -match "kids|ninos") {
        return "Samsung Kids: Ajustes > Bienestar digital y control parental, o desinstala Samsung Kids."
    }
    if ($n -match "guest|invitado") {
        return "Invitado: Ajustes > Administracion general > Usuarios (o Cuentas y copia de seguridad > Usuarios) y elimina el invitado."
    }
    if ($n -match "work|trabajo|profile|perfil") {
        return "Perfil de trabajo: Ajustes > Cuentas > Eliminar perfil de trabajo."
    }
    return "Busca en Ajustes > Administracion general o Cuentas y copia de seguridad > Usuarios."
}

function Obtener-Adb {
    $existente = Get-Command adb -ErrorAction SilentlyContinue
    if ($existente) { return $existente.Source }
    $base = Join-Path $env:LOCALAPPDATA "apk-guardian"
    $ruta = Join-Path $base "platform-tools\adb.exe"
    if (-not (Test-Path $ruta)) {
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
    return $ruta
}

Escribir "APK Guardian - activar Device Owner" "Cyan"
Escribir "Este asistente ejecuta el comando oficial de Android. No usa root ni borra datos."
Write-Host ""

$adb = Obtener-Adb
Ejecutar-Adb @("start-server") | Out-Null

# 1) Telefono conectado y autorizado
$lineas = @((Ejecutar-Adb @("devices")) -split '\r?\n')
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
$instalados = Ejecutar-Adb @("shell", "pm", "list", "packages", $paquete)
if ($instalados -notmatch ("package:" + [regex]::Escape($paquete) + "\s")) {
    Escribir "APK Guardian no esta instalada en el telefono. Instalala primero." "Yellow"
    Terminar 1
}

# 3) Ya es Device Owner?
$estado = Ejecutar-Adb @("shell", "dumpsys", "device_policy")
if ($estado -match "Device Owner:[\s\S]{0,300}com\.apkguardian") {
    Escribir "APK Guardian ya es Device Owner. No hay nada que hacer." "Green"
    Terminar 0
}

# 4) Informe: usuarios y cuentas (Android comprueba primero los usuarios y despues las cuentas)
Write-Host ""
Escribir "--- Informe del telefono ---" "Cyan"

$usuariosTxt = Ejecutar-Adb @("shell", "pm", "list", "users")
$usuarios = @()
foreach ($m in [regex]::Matches($usuariosTxt, 'UserInfo\{(\d+):([^:\}]*):')) {
    $usuarios += [pscustomobject]@{ Id = [int]$m.Groups[1].Value; Nombre = $m.Groups[2].Value }
}
$extras = @($usuarios | Where-Object { $_.Id -ne 0 })

if ($usuarios.Count -eq 0) {
    Escribir "Usuarios: no se pudieron leer." "Yellow"
} elseif ($extras.Count -eq 0) {
    Escribir "Usuarios: solo el principal. Correcto." "Green"
} else {
    Escribir ("Usuarios extra encontrados: " + $extras.Count + "  (Android NO permite Device Owner con ellos)") "Yellow"
    foreach ($u in $extras) {
        Escribir ("  - Usuario " + $u.Id + ": " + $u.Nombre) "Yellow"
        Escribir ("      " + (Pista-Usuario $u.Nombre))
    }
}

$cuentasTxt = Ejecutar-Adb @("shell", "dumpsys", "account")
$tipos = @()
foreach ($m in [regex]::Matches($cuentasTxt, "Account \{name=[^,]*, type=([^\}]+)\}")) {
    $tipos += $m.Groups[1].Value.Trim()
}
$tipos = @($tipos | Sort-Object -Unique)

if ($tipos.Count -eq 0) {
    Escribir "Cuentas: ninguna. Correcto." "Green"
} else {
    Escribir ("Cuentas encontradas: " + $tipos.Count + "  (Android suele rechazarlas; solo se muestra el tipo)") "Yellow"
    foreach ($t in $tipos) { Escribir ("  - " + $t + "  (" + (Nombre-Cuenta $t) + ")") }
}

Write-Host ""
if ($extras.Count -gt 0) {
    Escribir "Resultado: hoy Android rechazara Device Owner en este telefono." "Yellow"
    Escribir "Primero habria que eliminar los usuarios extra de arriba. Despues Android revisara las cuentas."
    if ($tipos.Count -gt 0) {
        Escribir "Con tantas cuentas es probable que tambien las rechace. Si no quieres desmontar tu telefono,"
        Escribir "usa la Opcion 2 de APK Guardian (Modulos > Administracion avanzada): funciona con todo puesto."
    }
    Terminar 1
}
if ($SoloRevisar) {
    if ($tipos.Count -gt 0) {
        Escribir "Resultado: no hay usuarios extra, pero las cuentas probablemente impediran Device Owner." "Yellow"
    } else {
        Escribir "Resultado: el telefono parece listo para Device Owner." "Green"
    }
    Terminar 0
}

if ($tipos.Count -gt 0) {
    Escribir "Se probara igual: si alguna cuenta es compatible, no tendras que quitar nada."
}
$respuesta = Read-Host "Escribe SI para activar Device Owner"
if ($respuesta -notmatch "^(si|SI|Si|sI)$") {
    Escribir "Cancelado. No se cambio nada."
    Terminar 0
}

# 5) Comando oficial
Write-Host ""
$salida = Ejecutar-Adb @("shell", "dpm", "set-device-owner", $receptor)
Write-Host $salida

if ($salida -match "Success") {
    Escribir "LISTO: Device Owner activado." "Green"
    Escribir "Abre APK Guardian > Modulos > Administracion avanzada: lo detecta solo."
    Escribir "Ya puedes volver a agregar tus cuentas y apagar la Depuracion USB."
    Terminar 0
}

if ($salida -match "accounts on the device" -or $salida -match "already some accounts") {
    Escribir "Android lo rechazo por las cuentas del telefono." "Yellow"
    Escribir "Para continuar habria que quitar TODAS las cuentas de la lista, incluidas las de apps"
    Escribir "(por ejemplo WhatsApp Business o TikTok), y volver a agregarlas despues."
    Escribir "Haz copia de tus datos antes. Si no quieres hacerlo, la Opcion 2 de APK Guardian funciona con todo puesto."
    Terminar 1
}
if ($salida -match "MANAGE_DEVICE_ADMINS") {
    Escribir "El telefono bloquea este comando por seguridad." "Yellow"
    Escribir "En Xiaomi, Redmi y POCO activa 'Depuracion USB (ajustes de seguridad)' en Opciones de desarrollador"
    Escribir "(puede pedir iniciar sesion con la cuenta Xiaomi) y vuelve a ejecutar este asistente."
    Terminar 1
}
if ($salida -match "several users" -or $salida -match "users on the device") {
    Escribir "Android lo rechazo porque hay mas de un usuario. Vuelve a ejecutar este asistente para ver cuales." "Yellow"
    Terminar 1
}
if ($salida -match "already.*owner") {
    Escribir "El telefono ya tiene otro propietario de dispositivo." "Yellow"
    Terminar 1
}
Escribir "No se pudo activar. Copia el mensaje de arriba y envialo para revisarlo." "Yellow"
Terminar 1
