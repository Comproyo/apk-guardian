# APK Guardian
Protección Android contra instalaciones no autorizadas, dentro de las capacidades oficiales de Android (sin root, sin factory reset).

Estado: **Etapa 1 – base del proyecto**.

## Compilar con GitHub Actions
1. Sube este proyecto a un repositorio de GitHub (rama `main`).
2. Pestaña **Actions** > **Android Build** > abre la última ejecución.
3. En **Artifacts** descarga `apk-guardian-debug` y descomprime el ZIP.
4. Copia `app-debug.apk` al teléfono e instálalo (permite "instalar apps desconocidas" para el navegador o gestor de archivos que uses).

## Compilar localmente
Android Studio (Ladybug o superior), JDK 17, abrir la carpeta y ejecutar `Run`, o `gradle assembleDebug`.

## Permisos
Etapa 1: ninguno.
