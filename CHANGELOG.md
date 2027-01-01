# Registro de cambios

## [0.11.0] - Horarios, pausa de internet y botón de llamada
- **Horarios de descanso** en el Modo infantil: por días y horas (también los que cruzan la medianoche, como 22:00 a 06:00).
  Durante el horario la pantalla infantil no muestra aplicaciones y muestra «Hora de descanso».
- **Pausa de internet**, manual (30 min, 1 h o 2 h) o dentro de un horario. Usa la protección web: bloquea todos los
  dominios salvo los que permitas durante la pausa. Reanudar pide el PIN.
- **Botón «Llamar»** con el nombre y el teléfono de los padres, siempre visible en la pantalla infantil. Abre el marcador;
  no necesita permisos y no llama sin que se toque llamar.
- La pantalla de Protección web muestra si internet está en pausa y permite elegir los dominios permitidos durante la pausa.
- Las copias de seguridad todavía no incluyen los horarios ni el contacto.
- Pruebas unitarias de horarios (incluida la medianoche), pausa, guardado de horarios y teléfonos.

## [0.10.1] - Aviso en tiempo real y recuperación tras reiniciar
- **Aviso en tiempo real, ahora sí activable.** Desde Android 8, un receptor del manifiesto ya no recibe «app instalada»
  con la app dormida, por eso nunca se verificaba. Ahora se escucha con un receptor en vivo mientras la app esté abierta,
  mientras la protección web esté encendida, o con el nuevo servicio opcional «Vigilar instalaciones al instante»
  (Segundo plano y batería), que muestra una notificación fija y silenciosa. El estado del Panel refleja si de verdad está escuchando.
- **Protección web tras reiniciar:** la recuperación ahora se intenta por tres caminos (al reiniciar, en la revisión horaria y al abrir
  la app) y comprueba si la VPN llegó a encenderse. El Historial y la pantalla de Protección web dicen qué ocurrió y por qué.
- La pantalla de Protección web explica cómo activar «VPN siempre activada» (lo más fiable) y muestra si Android la reconoce.
- Permisos nuevos, solo para el servicio opcional: FOREGROUND_SERVICE y FOREGROUND_SERVICE_SPECIAL_USE.
- Pruebas unitarias de la decisión de recuperación.

## [0.10.0] - Se retira Device Owner
- Se elimina todo lo relacionado con Device Owner: el asistente de activación, los bloqueos del sistema, los perfiles de
  protección, la salida de emergencia y su documentación. Ya no hay protecciones que dependan de él.
- «Protección contra desinstalación» pasa a ser una pantalla propia con el administrador de dispositivo básico,
  los botones «Revisar» para quitar el permiso de instalar apps y la guía de Google Play y Family Link.
- «Protección USB y ADB» conserva el estado real, el acceso a las opciones de desarrollador y el registro de cambios.
- El Panel muestra solo protecciones que funcionan en cualquier teléfono.
- Se quita el estado «REQUIERE DEVICE OWNER».
- Las entradas anteriores de este registro conservan su texto como historia del proyecto.

## [0.9.1] - Mejoras tras las pruebas
- **Corrección del PIN:** al cerrar la app desde Recientes y volver a abrirla, a veces no pedía el PIN hasta pasados unos minutos.
  La hora de salida se guardaba en la pantalla y se perdía al cerrarla. Ahora vive en la sesión y cerrar la app del todo siempre exige el PIN.
- Nuevo ajuste «Bloqueo automático»: al instante, 30 segundos o 2 minutos al salir de la app.
- **Aprobación de apps nuevas:** toda app nueva queda restringida (oculta) en el Modo infantil hasta que la apruebes, la mantengas
  restringida o la desinstales. No impide instalar: Android no lo permite sin Device Owner.
- **Avisar de cada app nueva:** aviso inmediato (si el sistema entrega la notificación de instalación) y en cada revisión.
- Protección web: nueva lista opcional de anuncios y rastreadores (AdAway), incluida publicidad engañosa.
- El Panel agrupa aparte lo que solo funciona con Device Owner, para no llenarlo de avisos.
- Play Store: la pantalla explica con claridad qué se puede y qué no hoy, y enlaza a la aprobación de apps nuevas.
- Pruebas unitarias del bloqueo por PIN y de la aprobación de apps.

## [0.9.0] - Etapa 9 (preparada, sin finalizar)
- Firma permanente de la app. La clave la genera GitHub una sola vez (`tools/configurar-firma.cmd`), se guarda como secreto
  del repositorio y nunca pasa por el código. Todas las compilaciones, debug y release, se firman con la misma clave, así que
  cada versión se instala encima de la anterior.
- Publicación de versiones: al subir una etiqueta `vX.Y.Z` se compila el APK release (R8), se verifica la firma y se crea
  la publicación con su huella SHA-256. Las versiones 0.x se marcan como pre-release.
- Cada compilación muestra la huella de la firma, falla si hay un archivo de claves en el repositorio y comprueba sin bloquear
  que la versión release compila.
- La app muestra la huella de su firma en Diagnóstico.
- Documentación: `docs/PUBLICAR.md` (firmar, publicar y actualizar) y `docs/VERSIONES.md`.
- El proyecto sigue abierto: la versión final 1.0.0 queda reservada.

## [0.8.0] - Etapa 8: diagnóstico, copias y base de datos
- Diagnóstico completo: dispositivo, parche de seguridad y 16 funciones, cada una con uno de los estados oficiales.
  Botón para compartir un informe sin PIN ni cuentas.
- Copias de seguridad: crear y restaurar ajustes, apps permitidas del modo infantil y listas web, con huella de integridad,
  validación estricta y PIN. No incluyen PIN, código de emergencia ni claves.
- Historial migrado a una base de datos Room (hasta 1000 eventos). Los eventos antiguos se migran solos. Sin borrado destructivo.
- Versionado semántico (`SemVer`) y guía de pruebas físicas (`docs/PRUEBAS.md`) y de compatibilidad (`docs/COMPATIBILIDAD.md`).
- Pruebas unitarias de copias, informe y versionado.

## [0.7.0] - Etapa 7: segundo plano
- Revisión periódica con WorkManager (cada hora, solo con batería suficiente, sin internet y sin servicio permanente).
- Recuperación tras reiniciar o actualizar: reprograma la revisión y reactiva la protección web si estaba encendida.
- Avisos de seguridad opcionales (apagados por defecto) solo para eventos de importancia alta.
- Vigilancia del administrador de dispositivo en cada revisión, además del aviso del sistema.
- Pantalla «Segundo plano y batería»: estado real, revisar ahora, guía por fabricante y acceso a ajustes de batería y VPN.
- Nuevo estado real en el Panel: «Vigilancia en segundo plano», que pasa a «LIMITADA POR EL FABRICANTE» solo con evidencia.
- Permisos nuevos: RECEIVE_BOOT_COMPLETED y POST_NOTIFICATIONS (este último solo se pide si activas los avisos).
- Documento `docs/BACKGROUND.md` con limitaciones de Doze y diferencias entre fabricantes.

## [0.6.1] - Etapa 6B: protección web
- Filtrado DNS local con una VPN que solo recibe las consultas DNS (no lee ni descifra HTTPS, no instala certificados).
- Listas públicas de dominios de malware (URLhaus) y phishing (Phishing Army), con direcciones de respaldo,
  descargadas solo cuando pulsas «Actualizar». Servicios esenciales protegidos para no dejar el teléfono sin internet.
- Lista negra y lista blanca propias; la blanca siempre gana. Apagar la protección pide el PIN.
- Los dominios bloqueados se registran en el Historial (categoría Web).
- Permisos nuevos: INTERNET (solo listas) y ACCESS_NETWORK_STATE.
- Pruebas unitarias de filtro de dominios, lectura de listas y paquetes DNS.

## [0.6.0] - Etapa 6A: USB y ADB, modo infantil, historial
- Protección USB y ADB: estado real de la depuración USB y de las opciones de desarrollador, acceso directo para apagarlas
  y registro de cada cambio (al abrir la app y mientras está abierta). Con Device Owner, bloqueo real con PIN.
- Modo infantil: pantalla de inicio propia que muestra solo las apps permitidas. Funciona con todas las cuentas puestas.
  Se activa como «aplicación de inicio» desde un diálogo oficial de Android, sin accesibilidad ni superposiciones.
- Historial: búsqueda, filtros por categoría, exportación a CSV y borrado, con PIN. El registro de acceso no se puede borrar.
- Perfil «Máxima» y controles individuales: nuevo bloqueo de depuración USB.

## [0.5.1] - Device Owner más fácil
- Asistente `tools/activar-device-owner.ps1` (y `.cmd`): un comando que descarga ADB oficial si hace falta, revisa el teléfono,
  muestra el tipo de cuentas, prueba con las cuentas puestas y explica el resultado.
- Protección en un toque con Device Owner: Apagada, Recomendada y Máxima, con controles individuales plegables.
- Interruptores en el Panel para «Bloqueo de instalaciones» y «Protección contra desinstalación».
- Opción 2 mejorada: interruptor del administrador, botón «Revisar» por cada app que puede instalar, y guía de Google Play.
- Pantalla de administración rediseñada con pasos plegables.

## [0.5.0] - Etapa 5: administración avanzada
- Pantalla «Administración avanzada»: opción 1 (Device Owner) con revisión de requisitos, guía y comando para copiar.
- Opción 2 (administrador de dispositivo, instalaciones y Google Play): aparece sola solo cuando Device Owner no está activo.
- Con Device Owner activo: bloqueos reales con DevicePolicyManager (instalaciones, archivos APK, desinstalaciones,
  forzar detención) y protección de APK Guardian contra desinstalación. Cada interruptor muestra el estado que informa Android.
- Desactivar un bloqueo exige el PIN. Botón «Liberar administración avanzada» como salida.
- Cambios de administración y de bloqueos quedan en el historial.
- Panel actualizado con estados reales de bloqueo de instalaciones, desinstalación y Play Store.
- Corrección del flujo de GitHub: espejo de Maven Central y reintentos de las pruebas (error 429).

## [0.4.0] - Etapa 4: detección de aplicaciones
- Administrador de aplicaciones: lista con origen de instalación (Google Play, otra tienda, archivo APK, USB/ADB, desconocido) y nivel de riesgo.
- Detalle por aplicación: versión, instalador, firma SHA-256, permisos sensibles y acceso a sus ajustes.
- Clasificación local de riesgo (bajo, medio, alto, sin información) basada en indicios, sin acusar de malware por permisos.
- Detección de nombres que imitan a apps conocidas y de firmas distintas a la app ya instalada.
- Análisis de archivos APK elegidos por el usuario: SHA-256, permisos, firma. No se instalan ni ejecutan y no salen del teléfono.
- Supervisión de instalaciones: revisión al abrir la app, receptor del sistema (con verificación real) y lista de apps que pueden instalar otras apps.
- Control de Play Store: origen de las apps y guía de controles parentales.
- Historial con eventos reales de aplicaciones y de acceso.
- Permiso nuevo: QUERY_ALL_PACKAGES (ver aplicaciones instaladas).
- Pruebas unitarias del análisis de riesgo, similitud de nombres, PIN y código de emergencia.

## [0.3.0] - Etapa 3: acceso seguro
- PIN de administrador de 6 dígitos con teclado propio, confirmación y rechazo de PIN triviales.
- Verificador: PBKDF2-HMAC-SHA256 con sal + HMAC con clave en Android Keystore. Nunca se guarda el PIN.
- Espera progresiva tras intentos fallidos (PIN: 5 libres, luego 30 s y se duplica hasta 1 h).
- Código de emergencia generado al azar (16 caracteres), de un solo uso, con bloqueo más estricto.
- Pantalla de bloqueo al abrir y tras 30 s en segundo plano; recuperación con código de emergencia.
- Interruptor real "Pedir PIN al abrir" en el Panel; desactivarlo exige el PIN.
- Registro local de eventos de acceso (últimos 50). Migrará a Room en la Etapa 6.
- Pantallas sensibles bloquean capturas de pantalla.
- Tipografía nueva (Sora y Manrope, licencia OFL) y animaciones en los pasos de configuración.

## [0.2.0] - Etapa 2: interfaz
- Tema naranja y blanco, navegación, panel, diagnóstico, configuración inicial.

## [0.1.0] - Etapa 1
- Proyecto base y GitHub Actions.
