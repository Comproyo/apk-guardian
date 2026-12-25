# APK Guardian
Protección Android contra instalaciones no autorizadas, dentro de las capacidades oficiales de Android (sin root, sin restablecer de fábrica).

Estado: **Etapa 9 preparada (sin finalizar) – firma y publicación**. Versión 0.10.1.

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
Android no permite que una app normal bloquee instalaciones. La app supervisa, avisa y deja aprobar cada app nueva; nunca finge que una protección está activa.

## Pruebas
Las pruebas unitarias se ejecutan en GitHub Actions (`gradle testDebugUnitTest`) o con `gradle testDebugUnitTest` en local.


## Segundo plano
Ver `docs/BACKGROUND.md`.

## Pruebas y compatibilidad
Ver `docs/PRUEBAS.md` y `docs/COMPATIBILIDAD.md`.

## Versiones
Ver `docs/VERSIONES.md` y `CHANGELOG.md`.
