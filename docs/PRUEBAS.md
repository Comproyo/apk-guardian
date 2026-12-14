# Pruebas en dispositivos físicos

Anota el resultado de cada escenario con: **OK**, **FALLA** o **N/A**, y una nota corta.
Antes de empezar, abre **Módulos → Diagnóstico → Compartir informe** y guarda el informe del teléfono.
Usa solo APK de prueba benignos. **Nunca instales malware real.**

| # | Escenario | Qué comprobar | Resultado | Notas |
|---|---|---|---|---|
| 1 | Instalar APK Guardian en un teléfono ya configurado | Se instala encima, sin restablecer | | |
| 2 | Comprobar que no se pierden datos | Fotos, contactos y apps siguen igual | | |
| 3 | Descargar un APK desde Chrome | Aparece en el Historial como origen «Archivo APK» | | |
| 4 | Descargar un APK desde Firefox | Ídem | | |
| 5 | Descargar un APK desde WhatsApp | Ídem | | |
| 6 | Intentar instalar desde un gestor de archivos | Con el permiso quitado, Android no deja instalar | | |
| 7 | Instalar desde Google Play | Origen «Google Play» y evento en el Historial | | |
| 8 | Cambiar permisos de una app | El análisis refleja el cambio | | |
| 9 | Conectar por USB | Estado de la depuración USB correcto | | |
| 10 | Encender y apagar la depuración (ADB) | El cambio aparece en el Historial | | |
| 11 | Reiniciar el teléfono | Evento «Teléfono reiniciado»; la protección web vuelve si estaba encendida | | |
| 12 | Consumo de batería | Ajustes > Batería: APK Guardian con consumo mínimo | | |
| 13 | Funcionamiento sin conexión | Todo funciona salvo «Actualizar» listas | | |
| 14 | Código de emergencia | Recupera el acceso y queda invalidado | | |
| 15 | Recuperación de configuración | Crear copia, borrar datos de la app, restaurar | | |
| 16 | Actualizar la app | Se instala encima conservando PIN y ajustes | | |
| 17 | Restricciones del fabricante | «Segundo plano y batería» muestra una revisión reciente tras 24 h | | |

## Matriz de dispositivos

| Fabricante | Modelo | Android | Escenarios probados | Observaciones |
|---|---|---|---|---|
| Samsung | | | | |
| Xiaomi / Redmi / POCO | | | | |
| Motorola | | | | |
| Huawei | | | | |
| OPPO / Realme | | | | |
| Sony | | | | |
| Honor | | | | |

Compatibilidad mínima: Android 10 (API 29). No se garantiza compatibilidad absoluta sin pruebas físicas.
