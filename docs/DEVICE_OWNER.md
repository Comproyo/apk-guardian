# Device Owner en APK Guardian

## Qué es y por qué hace falta
Android solo permite bloquear instalaciones y desinstalaciones de verdad a una app que sea **Device Owner**.
Una app normal no puede. APK Guardian no usa root, no toca el bootloader y **nunca activa Device Owner por su cuenta**:
lo activas tú con el asistente de la carpeta `tools`.

## Activación en 3 pasos
1. En el teléfono: Opciones de desarrollador > Depuración USB, y conectar por cable.
   En Xiaomi, Redmi y POCO activar también «Depuración USB (ajustes de seguridad)».
2. En la computadora, en la carpeta del proyecto:
   `powershell -ExecutionPolicy Bypass -File .\tools\activar-device-owner.ps1`
   (o doble clic en `tools\activar-device-owner.cmd`).
3. Cuando diga «LISTO», abrir APK Guardian > Módulos > Administración avanzada. Se detecta sola.

El asistente descarga las herramientas oficiales de Google si no están instaladas, comprueba el teléfono, muestra el
**tipo** de las cuentas que encuentra (nunca los nombres), ejecuta el comando oficial y explica cualquier error.

## Las cuentas (Google, Xiaomi, Samsung, Motorola…)
Android rechaza `dpm set-device-owner` en un teléfono ya configurado si hay cuentas incompatibles. No existe un método
oficial para saltarse esa regla y APK Guardian no usa métodos no oficiales. Qué hacer:
- **Probar primero con las cuentas puestas.** El asistente lo intenta sin quitar nada; algunas cuentas son compatibles.
- Si Android lo rechaza, el asistente indica cuáles. Puedes **quitarlas solo un momento**, volver a ejecutarlo y agregarlas
  de nuevo. No se borran fotos ni apps. Antes, revisa que tus contactos estén sincronizados (Samsung y Xiaomi).
- O **no quitar nada** y usar la opción 2.

Android comprueba **primero los usuarios y después las cuentas**:
- Debe haber un único usuario. En Samsung lo suelen crear Carpeta segura, Messenger doble y Samsung Kids; también un perfil
  de trabajo o un invitado. Apagar Messenger doble borra los datos de la app duplicada.
- Cada cuenta debe ser compatible. Cuentan también las de las apps (Google Meet, servicios Samsung, WhatsApp Business, TikTok).
  Si hay muchas, es lo más práctico usar la opción 2.

Para ver qué bloquea tu teléfono sin cambiar nada: `tools\revisar-telefono.cmd`
(o `.\tools\activar-device-owner.ps1 -SoloRevisar`).

## Con Device Owner activo
- **Protección en un toque:** Apagada, Recomendada (bloquea instalar APK desde archivos y protege APK Guardian; Google Play
  sigue funcionando) o Máxima (además bloquea todas las instalaciones, desinstalaciones y forzar detención).
- Controles individuales, cada uno con el estado real que informa Android.
- Apagar o desactivar pide el PIN. Sin PIN no se pueden activar bloqueos.
- **Salida:** «Liberar administración avanzada» quita los bloqueos y devuelve el control. No borra datos.
  No se ha probado en todos los fabricantes: se recomienda probar primero en un teléfono de repuesto.

## Opción 2: sin Device Owner (funciona con todas tus cuentas)
Aparece sola cuando Device Owner no está activo:
- **Administrador de dispositivo básico** (interruptor): obliga a desactivarlo en Ajustes antes de desinstalar y deja
  registro del intento. Es un obstáculo, no un bloqueo.
- **Quitar «Instalar apps desconocidas»** a navegadores, mensajería y gestores de archivos, con un botón «Revisar» por app.
- **Controles parentales de Google Play y Family Link.**

## Actualizar la app con bloqueos activos
«Bloquear todas las instalaciones» y «Bloquear instalación desde archivos» también impiden actualizar APK Guardian por archivo.
Apaga la protección con el PIN, instala la actualización y vuelve a activarla.
