# Device Owner en APK Guardian

## Qué es y por qué hace falta
Android solo permite bloquear instalaciones y desinstalaciones de verdad a una app que sea **Device Owner**.
Una app normal no puede. APK Guardian no usa root, no toca el bootloader y **nunca ejecuta el comando por su cuenta**.

## Condiciones de Android (teléfono ya configurado)
El comando `dpm set-device-owner` solo funciona si:
- No hay cuentas en el teléfono (Google, Samsung, Xiaomi, etc.).
- Hay un único usuario: sin perfil de trabajo, Carpeta segura, segundo espacio ni invitados.
- La depuración USB está activada.
- En Xiaomi, Redmi y POCO: activar también «Depuración USB (ajustes de seguridad)».

No hace falta restablecer de fábrica. Las cuentas se pueden volver a agregar después.

## Procedimiento
1. Copia de seguridad de fotos y chats.
2. Quitar cuentas y perfiles extra.
3. Activar Opciones de desarrollador y Depuración USB.
4. Conectar a la computadora y ejecutar:
   `adb shell dpm set-device-owner com.apkguardian/.admin.AdminReceiver`
5. Abrir APK Guardian > Módulos > Administración avanzada. La app detecta el cambio sola.
6. Volver a agregar las cuentas y apagar la Depuración USB.

## Salir
Administración avanzada > «Liberar administración avanzada» (pide el PIN). Quita los bloqueos y devuelve el control.
Esta operación no se ha probado en todos los fabricantes. Se recomienda probar primero en un teléfono de repuesto.

## Si no se puede activar (opción 2)
La app lo detecta y muestra alternativas:
- Administrador de dispositivo básico: obliga a desactivarlo en Ajustes antes de desinstalar y deja registro del intento.
  Es un obstáculo, no un bloqueo.
- Quitar el permiso «Instalar apps desconocidas» a navegadores, mensajería y gestores de archivos.
- Controles parentales de Google Play y Family Link.

## Actualizar la app con bloqueos activos
«Bloquear todas las instalaciones» y «Bloquear instalación desde archivos» también impiden actualizar APK Guardian.
Desactívalos con el PIN, instala la actualización y vuelve a activarlos.
