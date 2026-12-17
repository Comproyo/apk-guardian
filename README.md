# APK Guardian
Protección Android contra instalaciones no autorizadas, dentro de las capacidades oficiales de Android (sin root, sin restablecer de fábrica).

Estado: **Etapa 9 preparada (sin finalizar) – firma y publicación**. Versión 0.9.1.

## Firma y publicación
Ver `docs/PUBLICAR.md`. Primero, una sola vez: `tools\configurar-firma.cmd`.

## Compilar con GitHub Actions
1. Sube los cambios a la rama `main` (`actualizar.ps1`).
2. Pestaña **Actions** > **Android Build** > última ejecución.
3. En **Artifacts** descarga `apk-guardian-debug` y descomprime el ZIP.
4. Instala `app-debug.apk` sobre la versión anterior (mismo identificador, se conservan los datos).

## Compilar localmente
Android Studio, JDK 17, abrir la carpeta y ejecutar, o `gradle assembleDebug`.

## Permisos
- `QUERY_ALL_PACKAGES`: ver las aplicaciones instaladas.
- `INTERNET`: solo para descargar listas de dominios cuando pulsas «Actualizar».
- `ACCESS_NETWORK_STATE`: leer el DNS de la red.
- VPN local: solo si activas la protección web (Android pide autorización).
- `RECEIVE_BOOT_COMPLETED`: recuperar las tareas tras reiniciar.
- `POST_NOTIFICATIONS`: solo si activas los avisos.

## Alcance honesto
Sin Device Owner, la app supervisa e informa. El bloqueo real de instalaciones requiere Device Owner y no se simula.

## Pruebas
Las pruebas unitarias se ejecutan en GitHub Actions (`gradle testDebugUnitTest`) o con `gradle testDebugUnitTest` en local.

## Device Owner
Ver `docs/DEVICE_OWNER.md`. Se activa con `tools/activar-device-owner.ps1`; APK Guardian nunca lo hace por su cuenta.

## Segundo plano
Ver `docs/BACKGROUND.md`.

## Pruebas y compatibilidad
Ver `docs/PRUEBAS.md` y `docs/COMPATIBILIDAD.md`.

## Versiones
Ver `docs/VERSIONES.md` y `CHANGELOG.md`.
