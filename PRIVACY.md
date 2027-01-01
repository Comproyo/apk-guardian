# Privacidad

## Permisos
- `QUERY_ALL_PACKAGES`: ver la lista de aplicaciones instaladas, para identificar apps nuevas, su origen y su riesgo.
  La lista no sale del teléfono.
- `INTERNET`: solo para descargar las listas de dominios peligrosos cuando pulsas «Actualizar». Solo HTTPS. No se envía
  ningún dato de tu teléfono; el servidor de la lista solo ve tu dirección IP, como cualquier página web.
- `ACCESS_NETWORK_STATE`: leer el servidor DNS de tu red para reenviarle las consultas.
- VPN local (Android pide tu autorización): solo se activa si enciendes la protección web.
- `RECEIVE_BOOT_COMPLETED`: reprogramar la revisión y reactivar la protección web tras reiniciar. No recoge datos.
- `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_SPECIAL_USE`: solo para el servicio opcional de vigilancia en tiempo real, apagado por defecto. No recoge datos.
- `POST_NOTIFICATIONS`: avisos de seguridad locales, solo si tú los activas.

## Protección web
- La VPN solo recibe consultas DNS; el resto del tráfico no pasa por ella. No lee ni descifra HTTPS ni instala certificados.
- Las consultas permitidas se reenvían al DNS de tu red (o a Quad9 si no se puede leer) y no se guardan.
- Se registra en el historial, localmente, solo el nombre de los dominios bloqueados (máximo 30 por sesión).
- Si usas el navegador con «DNS seguro» o «DNS privado» fijo, esas consultas no pasan por el filtro.

## Segundo plano
La revisión periódica se hace dentro del teléfono, sin internet. Solo lee la lista de apps, la depuración USB y el estado del administrador, y escribe en el historial local.

## Datos guardados en el dispositivo
- Preferencias, verificadores del PIN y del código de emergencia (nunca el PIN ni el código) y 50 eventos de acceso.
- Copia de nombres de apps de usuario para detectar cambios, y hasta 1000 eventos de seguridad en una base de datos local.
- Apps permitidas del Modo infantil, tus horarios de descanso, el nombre y teléfono de los padres (solo para el botón «Llamar») y tus listas de dominios.
- Las listas descargadas (archivos de dominios).

## Copias de seguridad e informe de diagnóstico
Las copias se guardan donde tú elijas y sin PIN ni claves. El informe de diagnóstico se comparte solo si tú pulsas el botón, y no incluye PIN, cuentas ni lista de apps.

## Análisis de APK
El archivo se copia a la caché temporal solo para leer su manifiesto y se borra al terminar. El botón de VirusTotal abre tu
navegador con el hash (SHA-256); nunca se envía el archivo.

Las copias de seguridad automáticas de Android están desactivadas. Las tipografías Sora y Manrope se incluyen en la app (SIL OFL 1.1).
