# Firmar, compilar y publicar APK Guardian

## Por qué hace falta una firma permanente
Android solo deja instalar una versión nueva encima de la anterior si las dos están firmadas con la **misma clave**.
Las compilaciones de depuración de GitHub usan una clave temporal distinta cada vez, y eso obliga a desinstalar
(se pierden el PIN y los ajustes). La firma permanente lo evita. La clave **nunca** se guarda en el repositorio.

## 1. Crear la firma (una sola vez)
1. Sube el proyecto a GitHub con `actualizar.ps1` (debe incluir la carpeta `.github`).
2. Instala y activa GitHub CLI si no lo tienes: `winget install --id GitHub.cli -e` y luego `gh auth login`.
3. En la carpeta del proyecto: `tools\configurar-firma.cmd` (o `powershell -ExecutionPolicy Bypass -File .\tools\configurar-firma.ps1`).
4. El asistente pide a GitHub que genere la clave, la guarda como secreto (`SIGNING_KEYSTORE_BASE64` y `SIGNING_PASSWORD`),
   borra el archivo temporal y deja un **respaldo** en el Escritorio (`apk-guardian-firma-RESPALDO`).
5. **Copia ese respaldo a un lugar seguro fuera de la computadora y bórralo del Escritorio.** Sin la clave no se puede actualizar
   la app sin desinstalarla. Nunca la subas a GitHub.

Si el asistente no puede guardar los secretos, agrégalos a mano en GitHub > Settings > Secrets and variables > Actions.

## 2. Pasar de la firma anterior a la permanente (una vez)
La primera compilación con la firma nueva **no se instala encima** de la anterior. Sin perder tu configuración:
1. En la versión instalada: **Módulos → Copias de seguridad → Crear copia** y guárdala en Descargas.
2. Desinstala APK Guardian.
3. Instala el APK nuevo (Actions → Artifacts → `apk-guardian-debug`).
4. Crea un PIN nuevo y usa **Restaurar una copia**. El PIN y el código de emergencia no están en la copia: se crean de nuevo.

Desde ahí, cada versión se instala encima de la anterior. Para comprobarlo, mira **Diagnóstico → Firma de APK Guardian**:
la huella debe ser idéntica en todas las versiones. El registro de cada compilación en GitHub también la muestra.

## 3. Compilar para probar (APK Debug)
Cada vez que subes cambios (`actualizar.ps1`), GitHub compila y firma el APK. Descárgalo en Actions → Artifacts → `apk-guardian-debug`.

## 4. Publicar una versión (APK Release firmado)
1. Cambia `versionName` y `versionCode` en `app/build.gradle.kts` y agrega la sección de la versión en `CHANGELOG.md`.
2. Sube los cambios con `actualizar.ps1`.
3. Crea y sube la etiqueta (debe ser `v` + el `versionName`):
   ```powershell
   git tag v0.9.0
   git push origin v0.9.0
   ```
4. GitHub compila el APK release con R8, **verifica su firma** y crea la publicación con el APK y su huella SHA-256.
   Las versiones 0.x se marcan como «pre-release».
5. Descarga el APK desde Releases y comprueba la huella:
   ```powershell
   Get-FileHash .\apk-guardian-v0.9.0.apk -Algorithm SHA256
   ```
   El valor debe coincidir con el del archivo `.sha256`.

El flujo se niega a publicar si la etiqueta no coincide con `versionName`, o si faltan los secretos de firma.

## 5. Instalar una actualización
- Instala el APK encima de la versión anterior (mismo identificador `com.apkguardian`, misma firma). No hace falta desinstalar.
- Si el teléfono tiene **bloqueos de Device Owner** de instalación, desactívalos antes con tu PIN (Administración avanzada → Apagada),
  instala y vuelve a activarlos. Lo mismo si quitaste el permiso «Instalar apps desconocidas» a tu gestor de archivos o navegador.
- La app no se actualiza sola ni consulta internet para buscar versiones.

## Seguridad
- Las claves, contraseñas y keystores no se suben al repositorio. Un control en cada compilación falla si encuentra un archivo de claves.
- Si pierdes la clave o se filtra: genera una nueva con el asistente (pedirá confirmación) y desinstala una vez en cada teléfono.
