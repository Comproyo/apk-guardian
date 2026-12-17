# Versiones

Se usa versionado semántico `mayor.menor.parche`:
- **Parche** (0.5.1): correcciones y mejoras pequeñas.
- **Menor** (0.6.0): una función o etapa nueva.
- **Mayor** (1.0.0): reservada para la versión final, cuando el proyecto se declare terminado.

| Versión | Contenido |
|---|---|
| 0.1.0 | Etapa 1: base del proyecto y compilación en GitHub |
| 0.2.0 | Etapa 2: interfaz, tema naranja y blanco, navegación |
| 0.3.0 | Etapa 3: PIN, código de emergencia y almacenamiento seguro |
| 0.4.0 | Etapa 4: detección de aplicaciones, orígenes y análisis de APK |
| 0.5.0 / 0.5.1 | Etapa 5: administración avanzada y asistente de Device Owner |
| 0.6.0 / 0.6.1 | Etapa 6: USB y ADB, modo infantil, historial y protección web |
| 0.7.0 | Etapa 7: segundo plano, avisos y recuperación tras reiniciar |
| 0.8.0 | Etapa 8: diagnóstico completo, copias de seguridad y base de datos Room |
| 0.9.0 | Etapa 9 (preparada, sin finalizar): firma permanente y publicación de versiones |
| 0.9.1 | Mejoras tras las pruebas: PIN, aprobación de apps nuevas, anuncios y panel |

`versionCode` aumenta en 1 con cada versión. El historial detallado está en `CHANGELOG.md`.

## Pendiente antes de declarar la versión 1.0.0
- Activar Device Owner en un teléfono limpio y verificar los bloqueos y la salida de emergencia.
- Completar la matriz de pruebas en `docs/PRUEBAS.md` en más de un fabricante.
- Revisión final: avisos de lint, reglas de R8 en el APK release y documentación.
