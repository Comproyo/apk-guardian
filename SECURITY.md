# Seguridad

## Reglas
- No se guardan claves de firma, keystores ni contraseñas en el repositorio.
- No se requiere root, bootloader desbloqueado ni restablecimiento de fábrica.
- Una protección solo se muestra como activa cuando se verifica.

## PIN y código de emergencia (Etapa 3)
- PIN de 6 dígitos. Se rechazan repetidos, secuencias y patrones simples.
- Almacenamiento: sal aleatoria de 16 bytes, PBKDF2-HMAC-SHA256 (150 000 iteraciones) y HMAC-SHA256 con
  una clave no exportable de Android Keystore. Los datos copiados fuera del teléfono no sirven para adivinar el PIN.
- Intentos: tras 5 fallos, espera de 30 s que se duplica en cada fallo (tope 1 h). La espera usa reloj de pared y
  reloj monotónico; atrasar la hora no la salta mientras no se reinicie el teléfono.
- Código de emergencia: 16 caracteres aleatorios (unos 79 bits), generado en el dispositivo y mostrado una vez.
  Tras 3 fallos, espera de 5 min que se duplica (tope 24 h). Es de un solo uso.
- No existen códigos universales ni puertas traseras.

## Procedimiento de recuperación
1. Pantalla del PIN > "¿Olvidaste tu PIN?".
2. Ingresar el código de emergencia y crear un PIN nuevo.
3. Generar un código de emergencia nuevo (el anterior queda invalidado).
4. Si se pierden PIN y código: Ajustes de Android > Aplicaciones > APK Guardian > Almacenamiento > Borrar datos.
   Esto reinicia la app; no afecta fotos, contactos ni otras apps.

## Detección de aplicaciones (Etapa 4)
- Solo lectura: PackageManager. No se ejecuta ni se modifica ninguna aplicación.
- El riesgo es una orientación basada en indicios. Una app de una tienda nunca pasa de riesgo medio solo por permisos;
  una firma distinta a la de la misma app instalada sí sube a riesgo alto.
- La suplantación de nombres se compara con una lista corta de apps conocidas; es un indicio, no una prueba.
- El aviso en tiempo real del sistema no está garantizado con la app cerrada. La app lo marca como verificado solo
  cuando recibe un aviso real, y siempre compara con la última revisión al abrirse.

## Administración (sin Device Owner)
- APK Guardian no usa Device Owner ni ningún método de privilegios elevados.
- Usa el administrador de dispositivo básico, que solo obliga a desactivarlo antes de desinstalar la app.
  Es un obstáculo, no un bloqueo: puede desactivarse desde Ajustes, y cada intento queda en el historial.
- Desactivarlo desde la app exige el PIN.
- Android no permite que una app normal bloquee instalaciones ni desinstalaciones. La app supervisa, avisa y deja aprobar
  cada app nueva (queda restringida en el Modo infantil hasta que se apruebe).

## Modo infantil (Etapa 6A)
- Es una pantalla de inicio normal que el propietario elige; no usa accesibilidad, ni superposiciones, ni lee datos de otras apps.
- Salir a la configuración exige el PIN. No impide abrir Ajustes desde el panel de notificaciones ni instalar apps:
  combínalo con la protección contra desinstalación y la aprobación de apps nuevas.
- El historial exporta solo eventos de apps, administración y USB; nunca el PIN ni su verificador.

## Protección web (Etapa 6B)
- VPN local de solo-DNS. No intercepta HTTPS, no instala certificados y no redirige el tráfico normal.
- Las listas se descargan por HTTPS y solo a petición; se limita su tamaño y se descartan entradas no válidas.
- Las listas descargadas no pueden bloquear servicios esenciales (lista de seguridad interna). Lo que bloquees tú se respeta.
- Límites: una sola VPN activa en Android; el DNS privado fijo y el «DNS seguro» del navegador saltan el filtro;
  no se procesan consultas DNS sobre TCP.

## Segundo plano (Etapa 7)
- Sin servicio permanente: WorkManager cada hora, solo con batería suficiente. Una revisión que falla no reintenta.
- El estado «activa» se basa en la última ejecución real, no en que esté programada.
- Los avisos están apagados por defecto, son locales y solo cubren eventos de importancia alta.
- La reactivación de la protección web tras reiniciar solo ocurre si Android ya tiene el permiso de VPN concedido.

## Copias de seguridad y base de datos (Etapa 8)
- Las copias nunca contienen el PIN, el código de emergencia ni claves; llevan una huella SHA-256 y se validan campo por campo.
  No están cifradas: guárdalas en un lugar privado.
- Crear o restaurar una copia exige el PIN. Una copia de una versión más nueva se rechaza.
- El historial usa Room. Cada cambio de esquema sube la versión y trae su migración; no se usa borrado destructivo.
- El registro de intentos de PIN se guarda aparte y no se puede borrar desde la app.

## Firma y publicación (Etapa 9)
- La clave de firma se genera dentro de GitHub y se guarda solo como secreto del repositorio; nunca se sube al código.
  Cada compilación falla si encuentra un archivo de claves (`.jks`, `.keystore`, `.p12`, `.pfx`) en el repositorio.
- El archivo temporal con la clave dura un día y el asistente lo borra. El respaldo local es responsabilidad del propietario.
- El flujo de publicación verifica la firma con `apksigner` y publica la huella SHA-256 del APK.
- Si la clave se pierde o se filtra, hay que generar una nueva y desinstalar una vez en cada teléfono.

## Limitaciones conocidas
- El PIN protege APK Guardian, no impide desinstalarla desde Ajustes de Android: solo el administrador de dispositivo añade un paso previo.
- Si se reinicia el teléfono y se adelanta el reloj, una espera por intentos fallidos puede acortarse.
- Para reportar una vulnerabilidad, usa un aviso privado en la pestaña Security del repositorio.
