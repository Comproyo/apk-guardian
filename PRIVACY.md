# Privacidad
La aplicación no usa red y no envía datos a ningún servidor.

## Permiso
- `QUERY_ALL_PACKAGES`: ver la lista de aplicaciones instaladas. Android lo concede al instalar. Se usa solo para
  identificar aplicaciones nuevas, su origen y su nivel de riesgo. La lista no sale del teléfono.

## Datos guardados en el dispositivo
- Preferencias (tema, configuración inicial).
- Verificadores del PIN y del código de emergencia (nunca el PIN ni el código) y los últimos 50 eventos de acceso.
- Una copia de los nombres y paquetes de las apps de usuario para detectar cambios, y los últimos 200 eventos.

## Análisis de APK
El archivo se copia a la caché temporal solo para leer su manifiesto y se borra al terminar. No se sube a ningún servidor.
El botón de VirusTotal abre tu navegador con el hash (SHA-256) del archivo; nunca se envía el archivo.

Las copias de seguridad automáticas de Android están desactivadas. Las tipografías Sora y Manrope se incluyen en la app (SIL OFL 1.1).
