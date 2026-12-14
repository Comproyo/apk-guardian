# Compatibilidad

## Qué depende de la versión de Android
- **Android 10 (API 29):** mínimo. El instalador de una app se lee con una API anterior, sin el dato «quién inició la instalación».
- **Android 11 o superior:** se puede ver quién inició la instalación; la lista de apps requiere `QUERY_ALL_PACKAGES`.
- **Android 13 o superior:** los avisos piden permiso en tiempo de ejecución.
- **Android 14 o superior:** más restricciones de segundo plano; la revisión se apoya en WorkManager.

## Qué depende del fabricante
- **Gestión de batería:** ver `docs/BACKGROUND.md`.
- **Aviso del sistema al instalar apps:** algunos fabricantes no lo entregan con la app cerrada; la revisión periódica lo cubre.
- **Device Owner:** ver `docs/DEVICE_OWNER.md`. Samsung suele tener usuarios extra (Carpeta segura, Messenger doble) que lo impiden.
- **Xiaomi, Redmi y POCO:** requieren «Depuración USB (ajustes de seguridad)» para comandos de administración.
- **Huawei y Honor sin servicios de Google:** APK Guardian no usa servicios de Google; todo funciona con componentes de Android.

## Hallazgos de pruebas reales
- Samsung del propietario: Modo infantil, protección web, revisión en segundo plano y avisos funcionan con las cuentas puestas.
  Device Owner se rechaza por un usuario extra (`DUAL_APP`, Messenger doble) y por 6 tipos de cuenta.

El diagnóstico dentro de la app (Módulos → Diagnóstico) muestra el estado real de cada función en tu teléfono.
