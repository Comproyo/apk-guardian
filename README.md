# APK Guardian
Protección Android contra instalaciones no autorizadas, dentro de las capacidades oficiales de Android (sin root, sin restablecer de fábrica).

Estado: **Etapa 4 de 9 – detección de aplicaciones**.

## Compilar con GitHub Actions
1. Sube los cambios a la rama `main` (`actualizar.ps1`).
2. Pestaña **Actions** > **Android Build** > última ejecución.
3. En **Artifacts** descarga `apk-guardian-debug` y descomprime el ZIP.
4. Instala `app-debug.apk` sobre la versión anterior (mismo identificador, se conservan los datos).

## Compilar localmente
Android Studio, JDK 17, abrir la carpeta y ejecutar, o `gradle assembleDebug`.

## Permisos
- `QUERY_ALL_PACKAGES`: ver las aplicaciones instaladas (Android lo concede al instalar).

## Alcance honesto
Sin Device Owner, la app supervisa e informa. El bloqueo real de instalaciones requiere Device Owner y no se simula.

## Pruebas
Las pruebas unitarias se ejecutan en GitHub Actions (`gradle testDebugUnitTest`) o con `gradle testDebugUnitTest` en local.
